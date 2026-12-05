package cn.nukkit.network.protocol;

import lombok.ToString;

@ToString
public class EntityFallPacket extends DataPacket {

    public static final byte NETWORK_ID = ProtocolInfo.ENTITY_FALL_PACKET;

    public long eid;
    public float fallDistance;
    public boolean isInVoid;

    @Override
    public void decode() {
        if (ProtocolInfo.isLegacy014(this.protocol)) {
            this.eid = this.getLong();
            this.fallDistance = this.getFloat();
            this.isInVoid = this.getBoolean();
            return;
        }
        this.eid = this.getEntityRuntimeId();
        this.fallDistance = this.getLFloat();
        this.isInVoid = this.getBoolean();
    }

    @Override
    public void encode() {
        this.encodeUnsupported();
    }

    @Override
    public byte pid() {
        return NETWORK_ID;
    }
}
