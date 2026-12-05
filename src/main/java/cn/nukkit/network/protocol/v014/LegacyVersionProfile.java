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
 * <p>Today there is exactly one profile: the MCPE 0.14 family. Protocols
 * 45 / 46 / 60 / 70 are one wire-format family (Nukkit-Retro lineage), so
 * they share it. The id tables themselves are the ones audited in stage 2
 * of the port and live in {@link Legacy014Mapping}; this profile references
 * them rather than duplicating them.
 */
public final class LegacyVersionProfile {

    private static final LegacyVersionProfile PROFILE_014 = new LegacyVersionProfile("0.14");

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
        return null;
    }

    /** Item id exists in this client family's item set. */
    public boolean isItemKnown(int id) {
        return Legacy014Mapping.isKnownItemId(id);
    }

    /** Block id exists in this client family's block set. */
    public boolean isBlockKnown(int id) {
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
}
