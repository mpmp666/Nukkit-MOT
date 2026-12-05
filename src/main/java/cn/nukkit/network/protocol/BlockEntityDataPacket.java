package cn.nukkit.network.protocol;

import cn.nukkit.math.BlockVector3;
import lombok.ToString;

/**
 * @author MagicDroidX
 * Nukkit Project
 */
@ToString(exclude = "namedTag")
public class BlockEntityDataPacket extends DataPacket {

    public static final byte NETWORK_ID = ProtocolInfo.BLOCK_ENTITY_DATA_PACKET;

    public int x;
    public int y;
    public int z;
    public byte[] namedTag;

    @Override
    public byte pid() {
        return NETWORK_ID;
    }

    @Override
    public void decode() {
        if (ProtocolInfo.isLegacy014(this.protocol)) {
            // MCPE 0.14.x (PocketMine-MP ground truth): int32 x, int32 y,
            // int32 z, then the raw NBT bytes.
            this.x = this.getInt();
            this.y = this.getInt();
            this.z = this.getInt();
            this.namedTag = this.get();
            return;
        }
        BlockVector3 v = this.getBlockVector3();
        this.x = v.x;
        this.y = v.y;
        this.z = v.z;
        this.namedTag = this.get();
    }

    @Override
    public void encode() {
        this.reset();
        if (ProtocolInfo.isLegacy014(this.protocol)) {
            this.putInt(this.x);
            this.putInt(this.y);
            this.putInt(this.z);
            this.put(this.namedTag);
            return;
        }
        this.putBlockVector3(this.x, this.y, this.z);
        this.put(this.namedTag);
    }
}