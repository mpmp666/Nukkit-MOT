package cn.nukkit.network.protocol.v014;

import cn.nukkit.level.format.FullChunk;
import cn.nukkit.utils.BinaryStream;

/**
 * Serializes a MOT chunk into the MCPE 0.14.x whole-column payload:
 * [block ids 32768][block data nibbles 16384][sky light nibbles 16384]
 * [block light nibbles 16384][height map 256][biome colors 256 * int32]
 * [extra data int32 count = 0][block entity data].
 * <p>
 * The layout is the one the 0.14 clients parse, as implemented by the
 * Nukkit-Retro chunk request path and by MPMPESCore (both LGPL-era Nukkit
 * lineage code). Block ids and data come from MOT's own legacy accessors
 * (BlockState legacy id/data), so the values are already 0.14-era numeric
 * id/meta pairs.
 * <p>
 * Known lossy points of this first version (tracked in the project notes):
 * only y 0..127 is representable (MOT terrain above that is dropped), only
 * block layer 0 is sent (no extra/block-entity payload yet), and biome
 * colors are approximated per biome id instead of MOT's per-column colors,
 * which MOT does not store.
 */
public final class Legacy014ChunkSerializer {

    private Legacy014ChunkSerializer() {
    }

    public static byte[] serialize(FullChunk chunk) {
        BinaryStream stream = new BinaryStream();

        // Block ids: index (y << 8) + (z << 4) + x within each 16-high
        // section, sections stacked from y=0 to y=127.
        for (int y = 0; y < 128; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    stream.putByte((byte) Legacy014Mapping.toWireBlockId(chunk.getBlockId(x, y, z)));
                }
            }
        }

        // Nibble arrays: two blocks per byte, even x in the low nibble.
        putNibbles(stream, chunk, NibbleKind.DATA);
        putNibbles(stream, chunk, NibbleKind.SKY_LIGHT);
        putNibbles(stream, chunk, NibbleKind.BLOCK_LIGHT);

        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int height = chunk.getHeightMap(x, z);
                if (height < 0) height = 0;
                if (height > 255) height = 255;
                stream.putByte((byte) height);
            }
        }

        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int biomeId = chunk.getBiomeId(x, z);
                stream.putInt((biomeId << 24) | grassColor(biomeId));
            }
        }

        stream.putLInt(0); // no block extra data

        return stream.getBuffer();
    }

    private enum NibbleKind {
        DATA, SKY_LIGHT, BLOCK_LIGHT
    }

    private static void putNibbles(BinaryStream stream, FullChunk chunk, NibbleKind kind) {
        for (int y = 0; y < 128; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x += 2) {
                    int low = nibble(chunk, kind, x, y, z);
                    int high = nibble(chunk, kind, x + 1, y, z);
                    stream.putByte((byte) ((high << 4) | low));
                }
            }
        }
    }

    private static int nibble(FullChunk chunk, NibbleKind kind, int x, int y, int z) {
        return switch (kind) {
            case DATA -> chunk.getBlockData(x, y, z) & 0xf;
            case SKY_LIGHT -> chunk.getBlockSkyLight(x, y, z) & 0xf;
            case BLOCK_LIGHT -> chunk.getBlockLight(x, y, z) & 0xf;
        };
    }

    /**
     * Approximate grass tint per biome (RGB). Only affects foliage coloring
     * on the client; plains is the fallback for unlisted biomes.
     */
    private static int grassColor(int biomeId) {
        return switch (biomeId) {
            case 2, 17, 130 -> 0xBFA95A; // desert
            case 10, 11, 30, 31, 140, 141 -> 0x80B497; // frozen
            case 14, 15 -> 0x6A9A4E; // jungle-ish
            case 29, 157 -> 0x9BA95D; // savanna
            default -> 0x91BD59; // plains
        };
    }
}
