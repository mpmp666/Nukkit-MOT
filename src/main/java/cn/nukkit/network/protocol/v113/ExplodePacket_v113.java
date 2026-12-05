package cn.nukkit.network.protocol.v113;

import cn.nukkit.math.Vector3;
import cn.nukkit.network.protocol.DataPacket;

/**
 * author: MagicDroidX
 * Nukkit Project
 */
public class ExplodePacket_v113 extends DataPacket_v113 {

    public static final byte NETWORK_ID = ProtocolInfo_v113.EXPLODE_PACKET;

    public float x;
    public float y;
    public float z;
    public float radius;
    public Vector3[] records = new Vector3[0];

    @Override
    public byte pid() {
        return NETWORK_ID;
    }

    @Override
    public DataPacket clean() {
        this.records = new Vector3[0];
        return super.clean();
    }

    @Override
    public void decode() {
        this.decodeUnsupported();
    }

    @Override
    public void encode() {
        this.reset();
        if (cn.nukkit.network.protocol.ProtocolInfo.isLegacy014(this.protocol)) {
            // MCPE 0.14.x (PocketMine-MP ground truth): big-endian floats,
            // int32 record count, 3 single bytes per record.
            this.putFloat(this.x);
            this.putFloat(this.y);
            this.putFloat(this.z);
            this.putFloat(this.radius);
            this.putInt(this.records.length);
            for (Vector3 record : this.records) {
                this.putByte((byte) record.x);
                this.putByte((byte) record.y);
                this.putByte((byte) record.z);
            }
            return;
        }
        this.putVector3f(this.x, this.y, this.z);
        this.putVarInt((int) (this.radius * 32));
        this.putUnsignedVarInt(this.records.length);
        for (Vector3 record : records) {
            this.putBlockVector3((int) record.x, (int) record.y, (int) record.z);
        }
    }

}
