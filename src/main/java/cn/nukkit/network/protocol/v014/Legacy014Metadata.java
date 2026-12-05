package cn.nukkit.network.protocol.v014;

import cn.nukkit.entity.Entity;
import cn.nukkit.entity.data.EntityMetadata;
import cn.nukkit.utils.BinaryStream;

import java.nio.charset.StandardCharsets;

/**
 * Writes MOT entity metadata in the MCPE 0.14.x fixed-dictionary format:
 * a sequence of entries ([header byte: type << 5 | key][little-endian
 * value]) for a fixed key set, terminated by 0x7f. Ported from the
 * Nukkit-Retro legacy metadata writer (cn.nukkit.utils.Binary#
 * writeLegacyMetadata), LGPL-3, the same license as this project.
 * <p>
 * Only the keys a 0.14 client understands are emitted; MOT metadata keys
 * without a 0.14 counterpart are dropped by design (the format has no
 * extensible dictionary).
 */
public final class Legacy014Metadata {

    private Legacy014Metadata() {
    }

    public static byte[] write(EntityMetadata metadata) {
        BinaryStream stream = new BinaryStream();

        long flags = metadata.exists(Entity.DATA_FLAGS) ? metadata.getLong(Entity.DATA_FLAGS) : 0L;
        putByte(stream, 0, (int) (flags & 0xff));
        putShort(stream, 1, metadata.exists(Entity.DATA_AIR) ? metadata.getShort(Entity.DATA_AIR) : 300);
        putString(stream, 2, metadata.exists(Entity.DATA_NAMETAG) ? metadata.getString(Entity.DATA_NAMETAG) : "");
        putByte(stream, 3, hasFlag(flags, Entity.DATA_FLAG_CAN_SHOW_NAMETAG) || hasFlag(flags, Entity.DATA_FLAG_ALWAYS_SHOW_NAMETAG) ? 1 : 0);
        putByte(stream, 4, hasFlag(flags, Entity.DATA_FLAG_SILENT) ? 1 : 0);

        if (metadata.exists(Entity.DATA_POTION_COLOR)) {
            putInt(stream, 7, metadata.getInt(Entity.DATA_POTION_COLOR));
        }
        if (metadata.exists(Entity.DATA_POTION_AMBIENT)) {
            putByte(stream, 8, metadata.getByte(Entity.DATA_POTION_AMBIENT));
        }

        putByte(stream, 15, hasFlag(flags, Entity.DATA_FLAG_NO_AI) ? 1 : 0);

        if (metadata.exists(Entity.DATA_PLAYER_FLAGS)) {
            putByte(stream, 16, metadata.getByte(Entity.DATA_PLAYER_FLAGS));
        }
        if (metadata.get(Entity.DATA_PLAYER_BED_POSITION) instanceof cn.nukkit.entity.data.IntPositionEntityData bedPosition) {
            cn.nukkit.math.BlockVector3 pos = bedPosition.getData();
            if (pos != null) {
                putPos(stream, 17, pos.x, pos.y, pos.z);
            }
        }

        // No lead-holder entry: PocketMine-MP's 0.14 dictionary has no such
        // key, and the value cannot be encoded safely anyway — the only
        // 8-byte type in the 0.14 table is LONG (type id 8), which does not
        // fit the 3-bit type field of the entry header; the header this
        // writer previously emitted (type 7) reads back as ROTATION
        // (3 little-endian floats, 12 bytes) to a 0.14 parser, over-running
        // the 8 written bytes and desynchronising the rest of the blob.
        putByte(stream, 24, hasFlag(flags, Entity.DATA_FLAG_LEASHED) ? 1 : 0);

        stream.putByte((byte) 0x7f);
        return stream.getBuffer();
    }

    private static boolean hasFlag(long flags, int flag) {
        return (flags & (1L << flag)) != 0;
    }

    private static void putByte(BinaryStream stream, int id, int value) {
        stream.putByte((byte) (id & 0x1f));
        stream.putByte((byte) value);
    }

    private static void putShort(BinaryStream stream, int id, int value) {
        stream.putByte((byte) ((1 << 5) | (id & 0x1f)));
        stream.putLShort(value);
    }

    private static void putInt(BinaryStream stream, int id, int value) {
        stream.putByte((byte) ((2 << 5) | (id & 0x1f)));
        stream.putLInt(value);
    }

    private static void putString(BinaryStream stream, int id, String value) {
        byte[] bytes = (value == null ? "" : value).getBytes(StandardCharsets.UTF_8);
        stream.putByte((byte) ((4 << 5) | (id & 0x1f)));
        stream.putLShort(bytes.length);
        stream.put(bytes);
    }

    private static void putPos(BinaryStream stream, int id, int x, int y, int z) {
        stream.putByte((byte) ((6 << 5) | (id & 0x1f)));
        stream.putLInt(x);
        stream.putLInt(y);
        stream.putLInt(z);
    }

}
