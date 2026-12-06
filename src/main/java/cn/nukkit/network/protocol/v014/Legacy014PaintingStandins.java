package cn.nukkit.network.protocol.v014;

import java.util.Map;

/**
 * Painting motive stand-ins for the legacy families (round 13, item N3 of
 * the new-name audit): the AddPaintingPacket legacy encoding writes the
 * motive title and the client resolves it by name against its own Motive
 * table. The classic 26 motives (Kebab through BurningSkull) are that
 * table; MOT's twenty {@code newPainting} motives are 1.21-generation and
 * unknown to it. Kept separate from {@link LegacyVersionProfile} because
 * the table is long; the profile references it, following the round-7
 * entity stand-in layout.
 *
 * <p>Selection rule (as for entity stand-ins, the substitution happens
 * only in the encoder — the server-side entity keeps its real motive):
 * a classic motive of the same width×height where one exists. The
 * classic set has no 3×3 or 3×4 motive, so those map to the 4×3 pair
 * (Skeleton / DonkeyKong, alternating in registry order) — same area for
 * 3×4, closest area for 3×3, height exact for both. The four modern 4×2
 * motives share the only classic 4×2 (Fighters); there are not enough
 * distinct classics at that size to do otherwise. Where two modern
 * motives of one size exist and two classics are available, they get
 * distinct stand-ins so neighbouring paintings do not collapse into one
 * image.
 */
final class Legacy014PaintingStandins {

    private Legacy014PaintingStandins() {
    }

    /** Fills the stand-in map (modern motive title -> classic title). */
    static void fill(Map<String, String> map) {
        // 1x1 -> 1x1
        map.put("meditative", "Kebab");
        // 1x2 -> 1x2
        map.put("prairie_ride", "Wanderer");
        // 2x2 -> 2x2
        map.put("baroque", "Match");
        map.put("humble", "Bust");
        // 3x3 and 3x4 -> 4x3 (no classic exists at 3-wide sizes)
        map.put("bouquet", "Skeleton");
        map.put("cavebird", "DonkeyKong");
        map.put("cotan", "Skeleton");
        map.put("endboss", "DonkeyKong");
        map.put("fern", "Skeleton");
        map.put("owlemons", "DonkeyKong");
        map.put("sunflowers", "Skeleton");
        map.put("tides", "DonkeyKong");
        map.put("backyard", "Skeleton");
        map.put("pond", "DonkeyKong");
        // 4x2 -> 4x2 (Fighters is the only classic at this size)
        map.put("changing", "Fighters");
        map.put("finding", "Fighters");
        map.put("lowmist", "Fighters");
        map.put("passage", "Fighters");
        // 4x4 -> 4x4
        map.put("orb", "Pointer");
        map.put("unpacked", "Pigscene");
    }
}
