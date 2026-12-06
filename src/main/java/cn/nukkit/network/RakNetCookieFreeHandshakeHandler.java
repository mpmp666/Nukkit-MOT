package cn.nukkit.network;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.socket.DatagramPacket;
import io.netty.util.ReferenceCountUtil;
import lombok.extern.log4j.Log4j2;
import org.cloudburstmc.netty.channel.raknet.RakChildChannel;
import org.cloudburstmc.netty.channel.raknet.RakServerChannel;
import org.cloudburstmc.netty.channel.raknet.config.RakServerChannelConfig;
import org.cloudburstmc.netty.util.RakUtils;

import java.net.InetSocketAddress;

/**
 * Admits cookie-less OpenConnectionRequest2 handshakes while a RakNet cookie
 * mode is enabled.
 *
 * <p>With any cookie mode other than {@code NONE}, the transport's offline
 * handler only accepts OpenConnectionRequest2 datagrams that carry a server
 * cookie; the pre-cookie RakNet generations (which have no cookie concept)
 * are silently dropped before a session exists. This handler sits directly
 * in front of the offline handler and recognizes exactly one datagram shape:
 * a complete cookie-less OpenConnectionRequest2 (id + magic + address + mtu
 * + guid, nothing else). Such a request is completed here by creating the
 * child channel with protocol version 0 - the same value the session reads
 * for every connection when the cookie mode is {@code NONE} - and answering
 * with the stock OpenConnectionReply2. Every other datagram, including
 * cookie-carrying requests, is forwarded to the offline handler untouched,
 * so cookie validation and all connected-phase handling stay with the
 * transport.</p>
 *
 * <p>Installed by {@link RakNetInterface} only when the configured cookie
 * mode is not {@code NONE}; with {@code NONE} the transport already accepts
 * these requests and this handler is not part of the pipeline.</p>
 */
@Log4j2
public class RakNetCookieFreeHandshakeHandler extends ChannelInboundHandlerAdapter {

    public static final String NAME = "rak-cookiefree-handshake";

    private static final int ID_OPEN_CONNECTION_REQUEST_2 = 0x07;
    private static final int ID_OPEN_CONNECTION_REPLY_2 = 0x08;
    private static final int ID_ALREADY_CONNECTED = 0x12;
    private static final int ID_NO_FREE_INCOMING_CONNECTIONS = 0x14;

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) {
        if (msg instanceof DatagramPacket packet && isCookieFreeRequest2(ctx, packet.content())) {
            try {
                handleCookieFreeRequest2(ctx, packet);
            } catch (Throwable t) {
                log.warn("Failed to complete cookie-less handshake from {}", packet.sender(), t);
            } finally {
                ReferenceCountUtil.release(packet);
            }
            return;
        }
        ctx.fireChannelRead(msg);
    }

    /**
     * A cookie-less OpenConnectionRequest2 has a fixed length per address
     * family (34 bytes for IPv4, 56 for IPv6); a cookie-carrying one is
     * always 5 bytes longer, so length plus the address-type byte and the
     * unconnected magic identify the shape unambiguously.
     */
    private boolean isCookieFreeRequest2(ChannelHandlerContext ctx, ByteBuf buf) {
        int length = buf.readableBytes();
        if (length != 34 && length != 56) {
            return false;
        }
        int base = buf.readerIndex();
        if (buf.getUnsignedByte(base) != ID_OPEN_CONNECTION_REQUEST_2) {
            return false;
        }
        int addressType = buf.getUnsignedByte(base + 17);
        if ((addressType == 4 && length != 34) || (addressType == 6 && length != 56)) {
            return false;
        }
        ByteBuf magic = ((RakServerChannelConfig) ctx.channel().config()).getUnconnectedMagic();
        int magicLength = magic.readableBytes();
        if (length < 1 + magicLength) {
            return false;
        }
        int magicStart = magic.readerIndex();
        for (int i = 0; i < magicLength; i++) {
            if (buf.getByte(base + 1 + i) != magic.getByte(magicStart + i)) {
                return false;
            }
        }
        return true;
    }

    private void handleCookieFreeRequest2(ChannelHandlerContext ctx, DatagramPacket packet) {
        RakServerChannel serverChannel = (RakServerChannel) ctx.channel();
        RakServerChannelConfig config = (RakServerChannelConfig) ctx.channel().config();
        ByteBuf magic = config.getUnconnectedMagic();
        long guid = config.getGuid();
        InetSocketAddress sender = (InetSocketAddress) packet.sender();

        ByteBuf buffer = packet.content().duplicate();
        buffer.readerIndex(packet.content().readerIndex() + 1 + magic.readableBytes());
        RakUtils.readAddress(buffer); // sender address is authoritative; the embedded one is parsed and discarded, as in the stock handler
        int mtu = buffer.readUnsignedShort();
        long clientGuid = buffer.readLong();

        if (mtu < config.getMinMtu() || mtu > config.getMaxMtu()) {
            sendSimpleReply(ctx, packet, ID_ALREADY_CONNECTED, magic, guid);
            return;
        }

        RakServerChannel.ChildChannelCreationResult result =
                serverChannel.createChildChannel(sender, (InetSocketAddress) packet.recipient(), clientGuid, mtu, 0);
        RakChildChannel channel = result.channel();
        if (channel == null) {
            sendSimpleReply(ctx, packet,
                    result.failure() == RakServerChannel.ChildChannelCreationFailure.NO_FREE_INCOMING_CONNECTIONS
                            ? ID_NO_FREE_INCOMING_CONNECTIONS
                            : ID_ALREADY_CONNECTED,
                    magic, guid);
            return;
        }

        ByteBuf out = ctx.alloc().ioBuffer(35);
        out.writeByte(ID_OPEN_CONNECTION_REPLY_2);
        out.writeBytes(magic, magic.readerIndex(), magic.readableBytes());
        out.writeLong(guid);
        RakUtils.writeAddress(out, sender);
        out.writeShort(channel.config().getMtu());
        out.writeBoolean(false);
        ctx.writeAndFlush(RakUtils.datagramReply(out, packet));
    }

    private void sendSimpleReply(ChannelHandlerContext ctx, DatagramPacket packet, int packetId, ByteBuf magic, long guid) {
        ByteBuf out = ctx.alloc().ioBuffer(25);
        out.writeByte(packetId);
        out.writeBytes(magic, magic.readerIndex(), magic.readableBytes());
        out.writeLong(guid);
        ctx.writeAndFlush(RakUtils.datagramReply(out, packet));
    }
}
