package cn.nukkit.network.process.processor.common;

import cn.nukkit.GameVersion;
import cn.nukkit.Player;
import cn.nukkit.PlayerHandle;
import cn.nukkit.network.process.DataPacketProcessor;
import cn.nukkit.network.protocol.DataPacket;
import cn.nukkit.network.protocol.ProtocolInfo;
import cn.nukkit.network.protocol.TextPacket;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

/**
 * @author LT_Name
 */
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TextProcessor extends DataPacketProcessor<TextPacket> {

    public static final TextProcessor INSTANCE = new TextProcessor();

    @Override
    public void handle(@NotNull PlayerHandle playerHandle, @NotNull TextPacket pk) {
        Player player = playerHandle.player;
        if (!player.spawned || !player.isAlive()) {
            return;
        }

        if (pk.type == TextPacket.TYPE_CHAT) {
            String chatMessage = pk.message;
            if (ProtocolInfo.isLegacy014(playerHandle.getProtocol()) && chatMessage.startsWith("/")) {
                // MCPE 0.14 clients have no CommandRequestPacket: commands
                // arrive as chat text starting with '/'. Route them into the
                // command dispatcher (mirroring the v113/v137 command
                // processors) instead of broadcasting them as chat.
                cn.nukkit.event.player.PlayerCommandPreprocessEvent event =
                        new cn.nukkit.event.player.PlayerCommandPreprocessEvent(player, chatMessage);
                player.getServer().getPluginManager().callEvent(event);
                if (!event.isCancelled()) {
                    player.getServer().dispatchCommand(player, event.getMessage().substring(1));
                }
                return;
            }
            int breakLine = chatMessage.indexOf('\n');
            // Chat messages shouldn't contain break lines so ignore text afterwards
            if (breakLine != -1) {
                chatMessage = chatMessage.substring(0, breakLine);
            }
            player.chat(chatMessage);
        }
    }

    @Override
    public int getPacketId() {
        return ProtocolInfo.toNewProtocolID(ProtocolInfo.TEXT_PACKET);
    }

    @Override
    public Class<? extends DataPacket> getPacketClass() {
        return TextPacket.class;
    }

    @Override
    public boolean isSupported(GameVersion gameVersion) {
        return gameVersion.getProtocol() >= ProtocolInfo.v1_1_0
                || ProtocolInfo.isLegacy014(gameVersion.getProtocol());
    }
}
