package cn.nukkit.network.protocol.v014;

import cn.nukkit.item.Item;
import cn.nukkit.utils.BinaryStream;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Map;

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

    /**
     * Attribute names as the pre-0.16 clients know them (round 13). The
     * legacy clients resolve UpdateAttributesPacket entries by name against
     * their own attribute table and silently drop entries whose name is
     * not in it; the {@code minecraft:} namespace only arrived with 0.16,
     * so MOT's registry names never match. The eleven names below are the
     * complete attribute set of that generation, verified entry by entry
     * against the string tables of the genuine 0.14.x and 0.15.10 client
     * binaries and against the Genisys attribute table that served them in
     * production. Both legacy families share the table (0.15 kept the same
     * name generation). Names outside the table pass through unchanged:
     * the client ignores unknown names, so passthrough adds no risk.
     */
    private static final Map<String, String> LEGACY_ATTRIBUTE_NAMES = Map.ofEntries(
            Map.entry("minecraft:health", "generic.health"),
            Map.entry("minecraft:player.hunger", "player.hunger"),
            Map.entry("minecraft:player.saturation", "player.saturation"),
            Map.entry("minecraft:player.exhaustion", "player.exhaustion"),
            Map.entry("minecraft:movement", "generic.movementSpeed"),
            Map.entry("minecraft:knockback_resistance", "generic.knockbackResistance"),
            Map.entry("minecraft:absorption", "generic.absorption"),
            Map.entry("minecraft:follow_range", "generic.followRange"),
            Map.entry("minecraft:attack_damage", "generic.attackDamage"),
            Map.entry("minecraft:player.level", "player.level"),
            Map.entry("minecraft:player.experience", "player.experience")
    );

    /** The attribute name a legacy (0.14.x / 0.15.x) client knows, or the name itself when unmapped. */
    public static String toLegacyAttributeName(String name) {
        return name == null ? null : LEGACY_ATTRIBUTE_NAMES.getOrDefault(name, name);
    }
}
