package cn.nukkit.network.protocol.v014;

import cn.nukkit.network.protocol.DataPacket;
import cn.nukkit.network.protocol.ProtocolInfo;

import java.util.UUID;

/**
 * MCPE 0.14.x RemovePlayerPacket (wire id 0x97). MOT has no modern
 * RemovePlayerPacket class; PocketMine-MP sends this packet when a human
 * entity despawns, with layout: big-endian entity id + UUID.
 * <p>
 * pid() deliberately returns the closest modern analogue
 * ({@link ProtocolInfo#REMOVE_ENTITY_PACKET}); the wire id for legacy014
 * sessions comes from the packet pool registration, not from pid().
 */
public class RemovePlayerPacket_v014 extends DataPacket {

    public static final byte NETWORK_ID = ProtocolInfo_v014.REMOVE_PLAYER_PACKET;

    public long eid;
    public UUID clientId;

    @Override
    public void decode() {
        this.decodeUnsupported();
    }

    @Override
    public void encode() {
        this.reset();
        this.putLong(this.eid);
        this.putUUID(this.clientId);
    }

    @Override
    public byte pid() {
        return ProtocolInfo.REMOVE_ENTITY_PACKET;
    }
}
