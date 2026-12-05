package cn.nukkit.network.protocol;

import cn.nukkit.math.Vector3f;
import lombok.ToString;

@ToString
public class MovePlayerPacket extends DataPacket {

    public static final byte NETWORK_ID = ProtocolInfo.MOVE_PLAYER_PACKET;

    public static final int MODE_NORMAL = 0;
    public static final int MODE_RESET = 1;
    public static final int MODE_TELEPORT = 2;
    public static final int MODE_PITCH = 3;

    public long eid;
    public float x;
    public float y;
    public float z;
    public float yaw;
    public float headYaw;
    public float pitch;
    public int mode = MODE_NORMAL;
    public boolean onGround;
    public long ridingEid;
    public int teleportCause = 0;
    public int teleportItem = 0;
    public long frame;

    @Override
    public void decode() {
        if (ProtocolInfo.isLegacy014(this.protocol)) {
            // MCPE 0.14.x: big-endian entity id, position and yaw/headYaw/pitch
            // as big-endian floats, then mode and onGround bytes.
            this.eid = this.getLong();
            this.x = this.getFloat();
            this.y = this.getFloat();
            this.z = this.getFloat();
            this.yaw = this.getFloat();
            this.headYaw = this.getFloat();
            this.pitch = this.getFloat();
            this.mode = this.getByte();
            this.onGround = this.getByte() > 0;
            return;
        }
        this.eid = this.getEntityRuntimeId();
        Vector3f v = this.getVector3f();
        this.x = v.x;
        this.y = v.y;
        this.z = v.z;
        this.pitch = this.getLFloat();
        this.yaw = this.getLFloat();
        this.headYaw = this.getLFloat();
        this.mode = this.getByte();
        this.onGround = this.getBoolean();
        this.ridingEid = this.getEntityRuntimeId();
        if (this.protocol >= ProtocolInfo.v1_26_40) {
            // v2168 wraps the teleport block in a single outer boolean
            if (this.getBoolean()) {
                this.teleportCause = this.getLInt();
                this.teleportItem = this.getLInt();
            }
        } else if (this.mode == MODE_TELEPORT) {
            this.teleportCause = this.getLInt();
            this.teleportItem = this.getLInt();
        }
        if (protocol >= ProtocolInfo.v1_16_100) {
            this.frame = this.getUnsignedVarLong();
        }
    }

    @Override
    public void encode() {
        this.reset();
        if (ProtocolInfo.isLegacy014(this.protocol)) {
            this.putLong(this.eid);
            this.putFloat(this.x);
            this.putFloat(this.y);
            this.putFloat(this.z);
            this.putFloat(this.yaw);
            this.putFloat(this.headYaw);
            this.putFloat(this.pitch);
            this.putByte((byte) this.mode);
            this.putByte(this.onGround ? (byte) 1 : (byte) 0);
            return;
        }
        this.putEntityRuntimeId(this.eid);
        this.putVector3f(this.x, this.y, this.z);
        this.putLFloat(this.pitch);
        this.putLFloat(this.yaw);
        this.putLFloat(this.headYaw);
        this.putByte((byte) this.mode);
        this.putBoolean(this.onGround);
        this.putEntityRuntimeId(this.ridingEid);
        if (this.protocol >= ProtocolInfo.v1_26_40) {
            this.putBoolean(this.mode == MODE_TELEPORT);
            if (this.mode == MODE_TELEPORT) {
                this.putLInt(this.teleportCause);
                this.putLInt(this.teleportItem);
            }
        } else if (this.mode == MODE_TELEPORT) {
            this.putLInt(this.teleportCause);
            this.putLInt(this.teleportItem);
        }
        if (protocol >= ProtocolInfo.v1_16_100) {
            this.putUnsignedVarLong(this.frame);
        }
    }

    @Override
    public byte pid() {
        return NETWORK_ID;
    }
}
