package cn.nukkit.network.protocol.v014;

import cn.nukkit.network.protocol.DataPacket;

/**
 * MCPE 0.14.x FullChunkDataPacket (wire id 0xbf): chunk coordinates, a
 * column-order byte and the int32-prefixed serialized column payload built
 * by {@link Legacy014ChunkSerializer}. Layout follows the Nukkit-Retro
 * implementation of the same packet (LGPL-3, the same license as this
 * project).
 */
public class FullChunkDataPacket_v014 extends DataPacket {

    public static final byte ORDER_COLUMNS = 0;
    public static final byte ORDER_LAYERED = 1;

    public int chunkX;
    public int chunkZ;
    public byte order = ORDER_LAYERED;
    public byte[] data;

    @Override
    public byte pid() {
        return cn.nukkit.network.protocol.ProtocolInfo.FULL_CHUNK_DATA_PACKET;
    }

    @Override
    public void decode() {
        this.decodeUnsupported();
    }

    @Override
    public void encode() {
        this.reset();
        this.putInt(this.chunkX);
        this.putInt(this.chunkZ);
        this.putByte(this.order);
        this.putInt(this.data.length);
        this.put(this.data);
    }
}
