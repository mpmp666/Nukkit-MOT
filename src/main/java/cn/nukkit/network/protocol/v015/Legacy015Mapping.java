package cn.nukkit.network.protocol.v015;

import java.util.BitSet;

/**
 * Stage-2 downgrade mapping for the 0.15.x (legacy015) protocol line:
 * the block/item ids a 0.15 client knows, as the family's own table.
 *
 * <p>Composition: the Nukkit-Retro registration tables the 0.14 line is
 * built from ({@code Legacy014Mapping}, same provenance and audit) plus
 * the 0.15 increments, each verified present in the genuine 0.15.10
 * {@code libminecraftpe.so} by class/symbol census during the 0.15
 * research round:
 * <ul>
 *   <li>blocks 29 (sticky piston), 33 (piston), 34 (piston arm) —
 *       {@code Block::mPiston} / {@code mStickyPiston} / {@code mPistonArm};</li>
 *   <li>block 251 (observer) — {@code ObserverBlock};</li>
 *   <li>items 416/417/418/419 (horse armor) — {@code HorseArmorItem},
 *       {@code Horse::isHorseArmor};</li>
 *   <li>item 420 (lead) — {@code LeadItem};</li>
 *   <li>item 421 (name tag) — {@code NameTagItem}.</li>
 * </ul>
 * Every increment already appears in the Retro union tables the 0.14
 * lists were drawn from, so the resulting sets are numerically equal to
 * the 0.14 sets today; the point of this class is ownership — the 0.15
 * profile's known-set questions (recipe gate first of all) are answered
 * from the 0.15 table, and the two families' tables can diverge from
 * here without touching each other.
 */
public final class Legacy015Mapping {

    private static final BitSet BLOCK_IDS = new BitSet(512);
    private static final BitSet ITEM_IDS = new BitSet(1024);

    private static final int[] BLOCK_ID_LIST = {
            0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,
            18,19,20,21,22,23,24,25,26,27,28,29,30,31,32,33,34,35,
            37,38,39,40,41,42,43,44,45,46,47,48,49,50,51,52,53,54,
            55,56,57,58,59,60,61,62,63,64,65,66,67,68,69,70,71,72,
            73,74,75,76,77,78,79,80,81,82,83,85,86,87,88,89,90,91,
            92,93,94,95,96,97,98,99,100,101,102,103,104,105,106,107,108,109,
            110,111,112,113,114,115,116,117,118,119,120,121,122,123,124,125,126,127,
            128,129,130,131,132,133,134,135,136,138,139,140,141,142,143,144,145,146,
            147,148,149,150,151,152,153,154,155,156,157,158,159,160,161,162,163,164,
            165,167,168,169,170,171,172,173,174,175,178,179,180,181,182,183,184,185,
            186,187,193,194,195,196,197,198,199,200,201,203,206,208,209,218,219,220,
            221,222,223,224,225,226,227,228,229,231,232,233,234,235,236,237,240,243,
            244,246,247,250,251,
    };
    private static final int[] ITEM_ID_LIST = {
            256,257,258,259,260,261,262,263,264,265,266,267,268,269,270,271,272,273,
            274,275,276,277,278,279,280,281,282,283,284,285,286,287,288,289,290,291,
            292,293,294,295,296,297,298,299,300,301,302,303,304,305,306,307,308,309,
            310,311,312,313,314,315,316,317,318,319,320,321,322,323,324,325,328,329,
            330,331,332,333,334,336,337,338,339,340,341,342,344,345,346,347,348,349,
            350,351,352,353,354,355,356,357,358,359,360,361,362,363,364,365,366,367,
            368,369,370,371,372,373,374,375,376,377,378,379,380,381,382,383,384,385,
            388,389,390,391,393,394,395,396,397,398,399,400,403,404,405,406,407,408,
            409,410,411,412,413,414,415,416,417,418,419,420,421,422,423,424,426,427,
            428,429,430,431,432,433,437,438,441,444,445,457,458,459,460,461,462,463,
            466,
    };

    static {
        for (int id : BLOCK_ID_LIST) BLOCK_IDS.set(id);
        for (int id : ITEM_ID_LIST) ITEM_IDS.set(id);
    }

    private Legacy015Mapping() {
    }

    public static boolean isKnownBlockId(int id) {
        return id >= 0 && id < BLOCK_IDS.size() && BLOCK_IDS.get(id);
    }

    public static boolean isKnownItemId(int id) {
        // Block items (id < 256) are valid inventory content too.
        return isKnownBlockId(id) || (id >= 0 && id < ITEM_IDS.size() && ITEM_IDS.get(id));
    }
}
