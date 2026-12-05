package cn.nukkit.network.protocol.v014;

import cn.nukkit.Server;

import java.util.BitSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stage-2 downgrade mapping for the 0.14.x (legacy014) protocol line.
 *
 * <p>Ground truth for "which numeric ids exist in a 0.14 client" is the block/item
 * registration tables of Nukkit-Retro (the porting blueprint, LGPL-3; Retro targets
 * exactly these client versions): 221 block ids (0..251) and 181 item ids. An audit
 * on 2026-12-04 confirmed MOT's own BlockID/ItemID constants cover every Retro id
 * with zero name conflicts, so ids inside the Retro set pass through unchanged
 * (MOT's anvil/LevelDB chunk storage already keeps blocks in this legacy id space,
 * and item ids are the same classic numbering).
 *
 * <p>Ids OUTSIDE the set are post-0.14 content that a 0.14 client cannot render.
 * They are never passed through silently: blocks are substituted with stone and
 * item slots with air, and each distinct unknown id is logged once per server run.
 */
public final class Legacy014Mapping {

    private static final BitSet BLOCK_IDS = new BitSet(512);
    private static final BitSet ITEM_IDS = new BitSet(1024);
    private static final BitSet ENTITY_IDS = new BitSet(256);
    private static final Set<Integer> WARNED_BLOCKS = ConcurrentHashMap.newKeySet();
    private static final Set<Integer> WARNED_ITEMS = ConcurrentHashMap.newKeySet();

    private static final int[] BLOCK_ID_LIST = {0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20,21,22,23,24,25,26,27,28,29,30,31,32,33,34,35,37,38,39,40,41,42,43,44,45,46,47,48,49,50,51,52,53,54,55,56,57,58,59,60,61,62,63,64,65,66,67,68,69,70,71,72,73,74,75,76,77,78,79,80,81,82,83,85,86,87,88,89,90,91,92,93,94,95,96,97,98,99,100,101,102,103,104,105,106,107,108,109,110,111,112,113,114,115,116,117,118,119,120,121,122,123,124,125,126,127,128,129,130,131,132,133,134,135,136,138,139,140,141,142,143,144,145,146,147,148,149,150,151,152,153,154,155,156,157,158,159,160,161,162,163,164,165,167,168,169,170,171,172,173,174,175,178,179,180,181,182,183,184,185,186,187,193,194,195,196,197,198,199,200,201,203,206,208,209,218,219,220,221,222,223,224,225,226,227,228,229,231,232,233,234,235,236,237,240,243,244,246,247,250,251};
    private static final int[] ITEM_ID_LIST = {256,257,258,259,260,261,262,263,264,265,266,267,268,269,270,271,272,273,274,275,276,277,278,279,280,281,282,283,284,285,286,287,288,289,290,291,292,293,294,295,296,297,298,299,300,301,302,303,304,305,306,307,308,309,310,311,312,313,314,315,316,317,318,319,320,321,322,323,324,325,328,329,330,331,332,333,334,336,337,338,339,340,341,342,344,345,346,347,348,349,350,351,352,353,354,355,356,357,358,359,360,361,362,363,364,365,366,367,368,369,370,371,372,373,374,375,376,377,378,379,380,381,382,383,384,385,388,389,390,391,393,394,395,396,397,398,399,400,403,404,405,406,407,408,409,410,411,412,413,414,415,416,417,418,419,420,421,422,423,424,426,427,428,429,430,431,432,433,437,438,441,444,445,457,458,459,460,461,462,463,466};
    // Network entity type ids that exist in MCPE 0.14 (round 7). Three-way
    // ground truth: PocketMine-MP's 0.14-era entity registrations (the ids a
    // 0.14-native core puts on the wire), the Nukkit-Retro entity table, and
    // the genuine 0.14.3 libminecraftpe.so's own entity class table (dynamic
    // symbols). PM and the .so agree on the core set; the .so adds Witch (45),
    // Fireball (85), ThrownEnderpearl (87) and SmallFireball (94), which PM
    // never implemented server-side but the client factory knows. Retro's
    // horse family (23-27), PolarBear (28), Llama (29), Guardian (49/50),
    // Wither (52), EnderDragon (53), Shulker (54) and Endermite (55) are NOT
    // in the 0.14.3 binary at all (no such entity classes) — Retro registers
    // them for its newer protocol branches — so they are excluded here and
    // handled as stand-ins in Legacy014EntityStandins instead.
    private static final int[] ENTITY_ID_LIST = {10,11,12,13,14,15,16,17,18,19,20,21,22,32,33,34,35,36,37,38,39,40,41,42,43,44,45,64,65,66,68,69,77,80,81,82,83,84,85,86,87,90,93,94,96,97,98};
    static {
        for (int id : BLOCK_ID_LIST) BLOCK_IDS.set(id);
        for (int id : ITEM_ID_LIST) ITEM_IDS.set(id);
        for (int id : ENTITY_ID_LIST) ENTITY_IDS.set(id);
    }

    public static boolean isKnownEntityId(int id) {
        return id >= 0 && id < ENTITY_IDS.size() && ENTITY_IDS.get(id);
    }

    private Legacy014Mapping() {
    }

    public static boolean isKnownBlockId(int id) {
        return id >= 0 && id < BLOCK_IDS.size() && BLOCK_IDS.get(id);
    }

    public static boolean isKnownItemId(int id) {
        // Block items (id < 256) are valid inventory content too.
        return isKnownBlockId(id) || (id >= 0 && id < ITEM_IDS.size() && ITEM_IDS.get(id));
    }

    /** Block id for the 0.14 wire: unknown (post-0.14) ids become stone, never garbage. */
    public static int toWireBlockId(int id) {
        if (id == 0 || isKnownBlockId(id)) {
            return id;
        }
        if (WARNED_BLOCKS.add(id)) {
            Server.getInstance().getLogger().warning("[legacy014] block id " + id
                    + " does not exist in 0.14 clients; substituting stone in chunk/block data");
        }
        return 1;
    }

    /** Item id for the 0.14 wire: unknown (post-0.14) ids become air (0). */
    public static int toWireItemId(int id) {
        if (id == 0 || isKnownItemId(id)) {
            return id;
        }
        if (WARNED_ITEMS.add(id)) {
            Server.getInstance().getLogger().warning("[legacy014] item id " + id
                    + " does not exist in 0.14 clients; sending empty slot instead");
        }
        return 0;
    }
}
