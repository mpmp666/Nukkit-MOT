package cn.nukkit.network.protocol.v014;

import cn.nukkit.network.protocol.ProtocolInfo;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Version profile for a legacy client family: every version-specific data
 * set the legacy mechanisms need (item/block id sets, skin safety rules,
 * entity stand-ins, recipe policy) lives here as data, so the mechanism
 * code (skin sanitizer, recipe book, entity remapper) never hardcodes one
 * version's numbers. Adding support for another old version means adding
 * one profile instance with its tables; the mechanisms stay untouched.
 *
 * <p>Two profiles exist: the MCPE 0.14 family (protocols 45 / 46 / 60 /
 * 70, one wire-format family of Nukkit-Retro lineage) and the MCPE 0.15
 * family (protocols 81 / 82 / 83 / 84, one wire family per the Genisys
 * multi-protocol bridge's production record). The id tables themselves
 * are the ones audited in stage 2 of the port: the 0.14 family's live in
 * {@link Legacy014Mapping}; since 0.15 phase 3 the 0.15 family answers
 * from its own {@code Legacy015Mapping} (the same Retro tables plus the
 * .so-verified 0.15 increments — pistons, observer, horse gear, lead,
 * name tag). The skin safety tables are shared because the two families'
 * skin formats are of the same generation, and the entity stand-in table
 * is shared because every 0.14-known type id exists in 0.15 with the
 * same wire id.
 */
public final class LegacyVersionProfile {

    private static final LegacyVersionProfile PROFILE_014 = new LegacyVersionProfile("0.14");
    private static final LegacyVersionProfile PROFILE_015 = new LegacyVersionProfile("0.15");

    /** Protocols served by this profile. */
    public final Set<Integer> protocols = new HashSet<>();

    /** Skin image sizes (bytes) the client family's renderer accepts. */
    public final Set<Integer> skinSafeSizes = new HashSet<>();

    /** Skin model names the client family knows. */
    public final Set<String> skinSafeModels = new HashSet<>();

    /** Geometry names the client family knows. */
    public final Set<String> skinSafeGeometries = new HashSet<>();

    /**
     * Entity stand-ins for round 7: network type id the client family does
     * not have -> type id of the closest relative it does have. Filled by
     * {@link Legacy014EntityStandins}; read through
     * {@link #entityStandIn(int)} so no lookup can miss.
     */
    public final Map<Integer, Integer> entityStandIns = new HashMap<>();

    /** Fallback stand-in for entity types with no relative in the family. */
    public int entityFallbackStandIn;

    /**
     * Painting motive stand-ins for round 13: modern (1.21-generation)
     * motive title -> classic motive title this client family knows.
     * Filled by {@link Legacy014PaintingStandins}; read through
     * {@link #paintingMotiveFor(String)}.
     */
    public final Map<String, String> paintingStandIns = new HashMap<>();

    /**
     * TextPacket type-byte translation for round 17, outbound direction:
     * MOT's modern type value -> the value this client family understands
     * on the wire. Filled by {@link #fillTextTypes(LegacyVersionProfile)};
     * read through {@link #textTypeOut(int)} so no lookup can miss.
     */
    public final Map<Integer, Integer> textTypesOut = new HashMap<>();

    /** Inbound twin of {@link #textTypesOut}: wire value -> modern value. */
    public final Map<Integer, Integer> textTypesIn = new HashMap<>();

    private final String key;

    private LegacyVersionProfile(String key) {
        this.key = key;
        if ("0.14".equals(key)) {
            protocols.add(ProtocolInfo.v0_14_0);
            protocols.add(ProtocolInfo.v0_14_1);
            protocols.add(ProtocolInfo.v0_14_2);
            protocols.add(ProtocolInfo.v0_14_3);
            skinSafeSizes.add(8192);   // 64x32
            skinSafeSizes.add(16384);  // 64x64
            skinSafeModels.add("Standard_Steve");
            skinSafeModels.add("Standard_Alex");
            skinSafeModels.add("Standard_Custom");
            skinSafeModels.add("CustomSlim");
            skinSafeModels.add("Standard");
            skinSafeGeometries.add("geometry.humanoid.custom");
            skinSafeGeometries.add("geometry.humanoid.customSlim");
            entityFallbackStandIn = 32; // zombie: present in 0.14, humanoid, hostile-neutral silhouette
            Legacy014EntityStandins.fill014(this.entityStandIns);
            Legacy014PaintingStandins.fill(this.paintingStandIns);
            fillTextTypes(this);
        } else if ("0.15".equals(key)) {
            protocols.add(ProtocolInfo.v0_15_0);
            protocols.add(ProtocolInfo.v0_15_2);
            protocols.add(ProtocolInfo.v0_15_4);
            protocols.add(ProtocolInfo.v0_15_10);
            // Skin formats are of the same generation as 0.14 (same image
            // sizes, same model/geometry names); the 0.15 skin arrives in
            // the login JWT instead of the 0.14 login's raw fields, but the
            // sanitizer consumes the decoded Skin either way.
            skinSafeSizes.add(8192);   // 64x32
            skinSafeSizes.add(16384);  // 64x64
            skinSafeModels.add("Standard_Steve");
            skinSafeModels.add("Standard_Alex");
            skinSafeModels.add("Standard_Custom");
            skinSafeModels.add("CustomSlim");
            skinSafeModels.add("Standard");
            skinSafeGeometries.add("geometry.humanoid.custom");
            skinSafeGeometries.add("geometry.humanoid.customSlim");
            entityFallbackStandIn = 32; // zombie: present in 0.15 with the same wire id
            // Phase 1: the 0.14 stand-in table is reused verbatim. Every
            // mapping in it targets a type id that exists in 0.15, so no
            // 0.15 viewer can be shown an unknown type; types new in 0.15
            // (the horse family) still resolve to a stand-in until the
            // phase-2 table rebuild lets them pass through.
            Legacy014EntityStandins.fill014(this.entityStandIns);
            // Same reasoning for paintings: the 0.15 motive set is the
            // classic set of the same generation, so the round-13 table
            // (modern title -> classic title) applies unchanged.
            Legacy014PaintingStandins.fill(this.paintingStandIns);
            // Same reasoning for the TextPacket type bytes: the type
            // renumbering (JUKEBOX_POPUP inserted at 4, TIP/SYSTEM/WHISPER/
            // ANNOUNCEMENT shifted up) arrived with the 1.2 generation;
            // 0.15 still numbers TIP=4 / SYSTEM=5 exactly like 0.14 (one
            // TextPacket class serves 45-84 in the Genisys bridge record,
            // and Nukkit-Retro's single numbering spans 0.12-0.16), so the
            // 0.14 table applies unchanged. Kept as per-profile data so a
            // future family with a different numbering only changes data.
            fillTextTypes(this);
        }
    }

    /**
     * The TextPacket type numbering both legacy families share (round 17).
     * Keys/values are the numeric type bytes; the names are MOT's modern
     * constants (TextPacket) on the modern side and the 0.14-generation
     * constants (PocketMine's TextPacket, protocol-70 truth) on the wire
     * side:
     *
     * <pre>
     * modern                    wire   verdict
     * RAW            0       -> 0      same value
     * CHAT           1       -> 1      same value
     * TRANSLATION    2       -> 2      same value
     * POPUP          3       -> 3      same value
     * TIP            5       -> 4      renumbered in 1.2
     * SYSTEM         6       -> 5      renumbered in 1.2
     * </pre>
     *
     * Types with no entry here have no direct wire counterpart and are
     * collapsed by the encoder before this table is consulted
     * (JUKEBOX_POPUP -> POPUP; WHISPER / ANNOUNCEMENT / OBJECT /
     * OBJECT_WHISPER / OBJECT_ANNOUNCEMENT -> SYSTEM, the pre-0.16
     * collapse Nukkit-Retro performs). Undefined values pass through
     * unchanged in both directions.
     */
    private static void fillTextTypes(LegacyVersionProfile profile) {
        int[][] pairs = {
                {0, 0}, // RAW
                {1, 1}, // CHAT
                {2, 2}, // TRANSLATION
                {3, 3}, // POPUP
                {5, 4}, // TIP
                {6, 5}, // SYSTEM
        };
        for (int[] pair : pairs) {
            profile.textTypesOut.put(pair[0], pair[1]);
            profile.textTypesIn.put(pair[1], pair[0]);
        }
    }

    /** Profile key, e.g. "0.14". Used in log lines, never in logic. */
    public String key() {
        return key;
    }

    /** The profile serving a wire protocol, or null if it is not legacy. */
    public static LegacyVersionProfile forProtocol(int protocol) {
        if (PROFILE_014.protocols.contains(protocol)) {
            return PROFILE_014;
        }
        if (PROFILE_015.protocols.contains(protocol)) {
            return PROFILE_015;
        }
        return null;
    }

    /** Item id exists in this client family's item set. */
    public boolean isItemKnown(int id) {
        // Each family answers from its own table (0.15 phase 3): the
        // 0.15 set lives in Legacy015Mapping, the 0.14 set in
        // Legacy014Mapping; the two are numerically equal today (the
        // Retro union tables already carried the 0.15 increments), but
        // neither family reads through the other's table any more.
        if ("0.15".equals(key)) {
            return cn.nukkit.network.protocol.v015.Legacy015Mapping.isKnownItemId(id);
        }
        return Legacy014Mapping.isKnownItemId(id);
    }

    /** Block id exists in this client family's block set. */
    public boolean isBlockKnown(int id) {
        if ("0.15".equals(key)) {
            return cn.nukkit.network.protocol.v015.Legacy015Mapping.isKnownBlockId(id);
        }
        return Legacy014Mapping.isKnownBlockId(id);
    }

    /**
     * The type id a legacy viewer of this profile should be shown for a
     * server entity type: the type itself when the family has it, its
     * stand-in when it does not. Never returns an id outside the family's
     * entity set.
     */
    public int entityTypeFor(int type) {
        if (Legacy014EntityStandins.isKnownEntityType014(type)) {
            return type;
        }
        Integer standIn = this.entityStandIns.get(type);
        return standIn != null ? standIn : this.entityFallbackStandIn;
    }

    /**
     * The motive title a legacy viewer of this profile should be shown:
     * the title itself when the family knows it, its classic stand-in
     * when it does not (round 13). The server-side painting entity is
     * never rewritten — this is an encoding-time substitution only.
     */
    public String paintingMotiveFor(String title) {
        String standIn = this.paintingStandIns.get(title);
        return standIn != null ? standIn : title;
    }

    /**
     * The wire byte a legacy viewer of this profile must be sent for a
     * TextPacket of the given modern type (round 17). The caller collapses
     * types the family does not have (jukebox popup, whisper, object
     * family) onto POPUP/SYSTEM first; this table only renumbers.
     * Undefined modern values pass through unchanged.
     */
    public int textTypeOut(int modernType) {
        Integer wire = this.textTypesOut.get(modernType);
        return wire != null ? wire : modernType;
    }

    /**
     * The modern type value for a TextPacket type byte received from a
     * legacy client of this profile (round 17). Bytes outside the family's
     * type set pass through unchanged.
     */
    public int textTypeIn(int wireType) {
        Integer modern = this.textTypesIn.get(wireType);
        return modern != null ? modern : wireType;
    }
}
