package cn.nukkit.network.protocol;

import lombok.ToString;

/**
 * @author MagicDroidX
 * Nukkit Project
 */
@ToString
public class SetEntityMotionPacket extends DataPacket {

    public static final byte NETWORK_ID = ProtocolInfo.SET_ENTITY_MOTION_PACKET;

    public long eid;
    public float motionX;
    public float motionY;
    public float motionZ;
    /**
     * @since v662 1.20.70
     */
    public long tick;

    @Override
    public byte pid() {
        return NETWORK_ID;
    }

    @Override
    public void decode() {
        this.decodeUnsupported();
    }

    @Override
    public void encode() {
        this.reset();
        if (ProtocolInfo.isLegacy014(this.protocol)) {
            // MCPE 0.14.x (PocketMine-MP ground truth): batched form —
            // int32 entry count, then per entry big-endian eid + motion floats.
            // MCPE 0.15.x drops the count int: the body is a bare run of
            // 20-byte entries (Genisys bridge ground truth).
            if (!ProtocolInfo.isLegacy015(this.protocol)) {
                this.putInt(1);
            }
            this.putLong(this.eid);
            this.putFloat(this.motionX);
            this.putFloat(this.motionY);
            this.putFloat(this.motionZ);
            return;
        }
        this.putEntityRuntimeId(this.eid);
        this.putVector3f(this.motionX, this.motionY, this.motionZ);
        if (protocol >= ProtocolInfo.v1_20_70) {
            this.putUnsignedVarLong(this.tick);
        }
    }
}
