package cn.nukkit.network.protocol;

import cn.nukkit.utils.BinaryStream;
import lombok.ToString;

/**
 * Created on 2016/1/5 by xtypr.
 * Package cn.nukkit.network.protocol in project nukkit .
 */
@ToString
public class ChangeDimensionPacket extends DataPacket {

    public static final byte NETWORK_ID = ProtocolInfo.CHANGE_DIMENSION_PACKET;

    public int dimension;

    public float x;
    public float y;
    public float z;

    public boolean respawn;

    /**
     * Will be serialized as optional not present if null
     * @since v712
     */
    public Integer loadingScreenId = null;

    @Override
    public void decode() {
        this.dimension = this.getVarInt();
        var pos = this.getVector3f();
        this.x = pos.x;
        this.y = pos.y;
        this.z = pos.z;
        this.respawn = this.getBoolean();
        if (protocol >= ProtocolInfo.v1_21_20) {
            this.loadingScreenId = this.getOptional(null, BinaryStream::getLInt);
        }
    }

    @Override
    public void encode() {
        this.reset();
        if (ProtocolInfo.isLegacy014(this.protocol)) {
            if (ProtocolInfo.isLegacy015(this.protocol)) {
                // MCPE 0.15.x: dimension byte, the target position as
                // three big-endian floats, then the respawn byte
                // (Genisys bridge ground truth; the bridge filled the
                // position with zeros because the teleport that follows
                // carries it anyway — MOT's packet holds the real target,
                // which is written here).
                this.putByte((byte) this.dimension);
                this.putFloat(this.x);
                this.putFloat(this.y);
                this.putFloat(this.z);
                this.putByte((byte) (this.respawn ? 1 : 0));
                return;
            }
            // MCPE 0.14.x (PocketMine-MP ground truth): dimension byte plus
            // a zero byte; coordinates arrive via Respawn/MovePlayer.
            this.putByte((byte) this.dimension);
            this.putByte((byte) 0);
            return;
        }
        this.putVarInt(this.dimension);
        this.putVector3f(this.x, this.y, this.z);
        this.putBoolean(this.respawn);
        if (protocol >= ProtocolInfo.v1_21_20) {
            this.putOptionalNull(this.loadingScreenId, this::putLInt);
        }
    }

    @Override
    public byte pid() {
        return NETWORK_ID;
    }
}
