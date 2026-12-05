package cn.nukkit.network.protocol.v014;

import cn.nukkit.item.Item;
import cn.nukkit.utils.BinaryStream;

import java.nio.charset.StandardCharsets;

/**
 * Shared primitive codecs of the MCPE 0.14.x wire format. Unlike the modern
 * format, 0.14 strings and byte arrays are prefixed with a big-endian uint16
 * length (the pre-0.16 convention documented by the Nukkit-Retro project,
 * LGPL-3, the same license as this project).
 */
public final class Legacy014Codec {

    private Legacy014Codec() {
    }

    public static String getString(BinaryStream stream) {
        int length = stream.getShort() & 0xffff;
        return new String(stream.get(length), StandardCharsets.UTF_8);
    }

    public static void putString(BinaryStream stream, String value) {
        byte[] bytes = (value == null ? "" : value).getBytes(StandardCharsets.UTF_8);
        stream.putShort(bytes.length);
        stream.put(bytes);
    }

    /**
     * 0.14 item slot: air is a lone int16 zero; otherwise int16 id, uint8
     * count, int16 damage (or -1 when the item has no meta) and a
     * little-endian uint16-prefixed NBT blob. Follows the Nukkit-Retro
     * pre-0.16 slot codec (LGPL-3, the same license as this project).
     * The id written passes through {@link Legacy014Mapping}: ids that
     * did not exist in 0.14 are sent as air (and logged once), never as
     * a garbage id the client cannot interpret.
     */
    public static void putSlot(BinaryStream stream, Item item) {
        if (item == null || item.getId() == 0) {
            stream.putShort(0);
            return;
        }
        int wireId = Legacy014Mapping.toWireItemId(item.getId());
        if (wireId == 0) {
            stream.putShort(0);
            return;
        }
        stream.putShort(wireId);
        stream.putByte((byte) item.getCount());
        stream.putShort(item.hasMeta() ? item.getDamage() : -1);
        byte[] nbt = item.getCompoundTag();
        if (nbt == null) {
            nbt = new byte[0];
        }
        stream.putLShort(nbt.length);
        stream.put(nbt);
    }

    public static Item getSlot(BinaryStream stream) {
        int id = stream.getShort();
        if (id <= 0 || stream.feof()) {
            return Item.get(0, 0, 0);
        }
        int count = stream.getByte() & 0xff;
        int damage = stream.getShort();
        int nbtLength = stream.getLShort() & 0xffff;
        byte[] nbt = nbtLength > 0 ? stream.get(nbtLength) : new byte[0];
        Item item = Item.get(id, damage, count);
        if (nbt.length > 0) {
            item.setCompoundTag(nbt);
        }
        return item;
    }
}
