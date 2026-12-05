package cn.nukkit.network.protocol.v113;

import cn.nukkit.math.BlockVector3;

/**
 * @author Nukkit Project Team
 */
public class RemoveBlockPacket_v113 extends DataPacket_v113 {

    public static final byte NETWORK_ID = ProtocolInfo_v113.REMOVE_BLOCK_PACKET;

    public int x;
    public int y;
    public int z;

    @Override
    public void decode() {
        if (cn.nukkit.network.protocol.ProtocolInfo.isLegacy014(this.protocol)) {
            // MCPE 0.14.x (PocketMine-MP ground truth): big-endian entity id
            // (discarded, mirrors PM), then int32 x, int32 z, uint8 y.
            this.getLong();
            this.x = this.getInt();
            this.z = this.getInt();
            this.y = this.getByte();
            return;
        }
        BlockVector3 v = this.getBlockVector3();
        this.x = v.x;
        this.y = v.y;
        this.z = v.z;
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
