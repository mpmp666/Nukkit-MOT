package cn.nukkit.network.protocol.v014;

import java.util.Map;

/**
 * Entity type tables for the 0.14 family (round 7): which network entity
 * type ids exist in MCPE 0.14, and — for every type MOT can spawn that
 * 0.14 does not have — the closest 0.14 relative to show legacy viewers
 * instead. Ground truth: PocketMine-MP's 0.14 entity registrations and
 * the Nukkit-Retro entity table, cross-checked in round 7 of the port.
 *
 * <p>Kept separate from {@link LegacyVersionProfile} because the tables
 * are long; the profile references them.
 */
final class Legacy014EntityStandins {

    private Legacy014EntityStandins() {
    }

    /** Network entity type ids that exist in MCPE 0.14. */
    static boolean isKnownEntityType014(int type) {
        return Legacy014Mapping.isKnownEntityId(type);
    }

    /**
     * Fills the stand-in map (unknown type -> 0.14 relative) for the 0.14
     * profile. Completed in round 7; every type MOT can generate must end
     * up either known or present here — the profile falls back to a
     * generic stand-in for anything missing, so a gap degrades the model,
     * never the client's stability.
     *
     * <p>Selection rule: the closest relative that exists in 0.14 — same
     * species first (bogged -> skeleton), then same family/role (illagers
     * -> zombie villager, the 0.14 hostile villager-kin), then same
     * locomotion/habitat (aquatic -> squid, small flying -> bat, small
     * projectile -> snowball). Mounts map to the pig, 0.14's only rideable
     * mount. Where MOT's own identifier downgrade chain (AddEntityPacket)
     * already picks a stand-in for newer-version clients and that target
     * exists in 0.14, the same choice is kept (warden -> iron golem,
     * creaking -> enderman, breeze -> blaze, wind charges -> snowball,
     * sniffer/armadillo -> pig). Every target below is in the 0.14 set.
     */
    static void fill014(Map<Integer, Integer> standIns) {
        // Large quadrupeds (0.14 has no horse family at all; the cow is
        // its largest quadruped, the pig its only rideable mount).
        standIns.put(23, 11);   // horse -> cow
        standIns.put(24, 11);   // donkey -> cow
        standIns.put(25, 11);   // mule -> cow
        standIns.put(26, 34);   // skeleton horse -> skeleton (undead variant to its base)
        standIns.put(27, 32);   // zombie horse -> zombie (undead variant to its base)
        standIns.put(28, 11);   // polar bear -> cow
        standIns.put(29, 13);   // llama -> sheep
        standIns.put(113, 11);  // panda -> cow
        standIns.put(59, 11);   // ravager -> cow
        standIns.put(138, 11);  // camel -> cow (MOT precedent camel->horse, chained to horse's stand-in)
        standIns.put(139, 12);  // sniffer -> pig
        // Small flying creatures -> bat.
        standIns.put(30, 19);   // parrot -> bat
        standIns.put(58, 19);   // phantom -> bat
        standIns.put(105, 19);  // vex -> bat
        standIns.put(122, 19);  // bee -> bat
        standIns.put(134, 19);  // allay -> bat
        // Aquatic creatures -> squid, 0.14's only aquatic mob.
        standIns.put(31, 17);   // dolphin -> squid
        standIns.put(49, 17);   // guardian -> squid
        standIns.put(50, 17);   // elder guardian -> squid
        standIns.put(74, 17);   // turtle -> squid
        standIns.put(108, 17);  // pufferfish -> squid
        standIns.put(109, 17);  // salmon -> squid
        standIns.put(111, 17);  // tropical fish -> squid
        standIns.put(112, 17);  // cod -> squid
        standIns.put(129, 17);  // glow squid -> squid
        standIns.put(130, 17);  // axolotl -> squid
        standIns.put(133, 17);  // tadpole -> squid
        // Undead variants -> their 0.14 base species.
        standIns.put(46, 34);   // stray -> skeleton
        standIns.put(48, 34);   // wither skeleton -> skeleton
        standIns.put(144, 34);  // bogged -> skeleton
        standIns.put(47, 32);   // husk -> zombie
        standIns.put(110, 32);  // drowned -> zombie
        // Villager-kin: modern villagers are the same species; illagers are
        // hostile villager-kin, shown as the 0.14 zombie villager.
        standIns.put(115, 15);  // villager v2 -> villager
        standIns.put(118, 15);  // wandering trader -> villager
        standIns.put(51, 15);   // npc -> villager
        standIns.put(116, 44);  // zombie villager v2 -> zombie villager
        standIns.put(57, 44);   // vindicator -> zombie villager
        standIns.put(104, 45);  // evoker -> witch (0.14's only caster model)
        standIns.put(114, 34);  // pillager -> skeleton (ranged humanoid)
        // Pig-kin of the modern nether.
        standIns.put(123, 36);  // piglin -> zombie pigman
        standIns.put(127, 36);  // piglin brute -> zombie pigman
        standIns.put(124, 12);  // hoglin -> pig
        standIns.put(126, 12);  // zoglin -> pig
        standIns.put(125, 12);  // strider -> pig (rideable mount)
        // Bosses and big brutes.
        standIns.put(52, 41);   // wither -> ghast (flying, projectile boss)
        standIns.put(53, 41);   // ender dragon -> ghast
        standIns.put(147, 41);  // happy ghast -> ghast
        standIns.put(131, 20);  // warden -> iron golem
        standIns.put(148, 20);  // copper golem -> iron golem
        standIns.put(146, 38);  // creaking -> enderman
        // Elementals and their projectiles.
        standIns.put(140, 43);  // breeze -> blaze
        standIns.put(141, 81);  // breeze wind charge -> snowball
        standIns.put(143, 81);  // wind charge -> snowball
        standIns.put(79, 85);   // dragon fireball -> fireball
        standIns.put(89, 85);   // wither skull -> fireball
        standIns.put(91, 85);   // wither skull (dangerous) -> fireball
        // Remaining mobs with a clear 0.14 relative.
        standIns.put(54, 37);   // shulker -> slime (stationary cube)
        standIns.put(55, 39);   // endermite -> silverfish
        standIns.put(75, 22);   // cat -> ocelot (its 0.14 wild form)
        standIns.put(121, 14);  // fox -> wolf
        standIns.put(128, 13);  // goat -> sheep
        standIns.put(132, 18);  // frog -> rabbit (small hopper)
        standIns.put(142, 12);  // armadillo -> pig
        standIns.put(103, 32);  // evocation fangs -> zombie (no 0.14 relative; generic fallback)
        // Projectiles and thrown objects -> the generic small projectile,
        // or the closest 0.14 projectile of the same role.
        standIns.put(70, 87);   // eye of ender -> ender pearl (same ender thrown family)
        standIns.put(72, 94);   // firework rocket -> small fireball (glowing flying projectile)
        standIns.put(76, 94);   // shulker bullet -> small fireball (small guided projectile)
        standIns.put(102, 81);  // llama spit -> snowball
        standIns.put(73, 80);   // thrown trident -> arrow
        standIns.put(101, 86);  // lingering potion -> thrown potion
        // Objects with no 0.14 relative: explicit placeholders so no type is
        // left to chance; the model is wrong by necessity, the entity is
        // visible and the client stable.
        standIns.put(61, 32);   // armor stand -> zombie (displays worn armor)
        standIns.put(71, 65);   // end crystal -> primed TNT (explosive object)
        standIns.put(95, 32);   // area effect cloud -> zombie (fallback model)
        standIns.put(100, 84);  // command block minecart -> minecart
        standIns.put(218, 90);  // chest boat -> boat
        standIns.put(62, 32);   // tripod camera (identifier table only) -> zombie
        standIns.put(88, 32);   // leash knot (identifier table only) -> zombie
        standIns.put(145, 32);  // ominous item spawner (identifier table only) -> zombie
        standIns.put(56, 32);   // agent (identifier table only) -> zombie (research table's catch-all)
        standIns.put(106, 32);  // ice bomb (identifier table only) -> zombie (catch-all)
        standIns.put(107, 32);  // balloon (identifier table only) -> zombie (catch-all)
        standIns.put(63, 32);   // player (identifier table only; humans are
                                // presented via AddPlayer, never AddEntity) -> zombie
    }
}
