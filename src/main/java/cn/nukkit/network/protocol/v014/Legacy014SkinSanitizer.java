package cn.nukkit.network.protocol.v014;

import cn.nukkit.Server;
import cn.nukkit.entity.data.Skin;

import java.util.Set;

/**
 * Reduces a presented player's skin to the exact set a genuine MCPE 0.14.x
 * client can itself produce, before the skin is written into a legacy014
 * PlayerList entry.
 * <p>
 * Why this exists (round-4 lesson): the headless oracle clients used for
 * local acceptance never run the client's skin <em>render</em> path — they
 * parse packets but never build a player model or upload a skin texture.
 * Round 3 proved the parse layer tolerates a 128x128 skin (the batch
 * sub-packet length contains the uint16 overflow), yet a real 0.14.3 phone
 * still crashed when a modern (26.x) player was on the server: the crash
 * lives in the render path, which consumes the model name and the texture
 * bytes the parse layer merely carried. Protocol-level safety therefore has
 * to be enforced by construction: a legacy viewer may only ever receive
 * skin shapes a 0.14 client could have sent itself.
 * <p>
 * Ground truth is PocketMine-MP (protocol 70): it accepts login skins only
 * at 64x32 (8192 bytes) or 64x64 (16384 bytes) and disconnects anything else
 * (Player.php checkSkin), and the skin name it forwards is the model name
 * the 0.14 client itself sent at login — one of the model names defined by
 * the 0.14 client ("Standard_Steve", "Standard_Alex", "Standard_Custom",
 * "CustomSlim", plain "Standard"). A modern client instead stores an opaque
 * SkinId (typically a UUID, or MOT's generated "&lt;uuid&gt;.Custom"), skin
 * images up to 256x256 persona size, and modern geometry names; none of
 * that may reach a legacy viewer.
 * <p>
 * Only the legacy014 encoding of PlayerListPacket calls this; modern
 * viewers keep receiving the untouched skin. The presented player's own
 * Skin object is never mutated — sanitization happens per encode, on local
 * values only, so the same entry can still be encoded in full for modern
 * recipients.
 */
public final class Legacy014SkinSanitizer {

    /** Model name sent when a skin has to be replaced (MOT/PM default custom model). */
    public static final String DEFAULT_SKIN_NAME = "Standard_Custom";

    /** Skin model names a genuine 0.14 client can put on the wire at login. */
    private static final Set<String> SAFE_SKIN_NAMES = Set.of(
            "Standard",
            "Standard_Steve",
            "Standard_Alex",
            "Standard_Custom",
            "CustomSlim");

    /** Geometry names the 0.14 humanoid model set knows. */
    private static final Set<String> SAFE_GEOMETRY_NAMES = Set.of(
            "geometry.humanoid.custom",
            "geometry.humanoid.customSlim");

    private Legacy014SkinSanitizer() {
    }

    /** Outcome of one sanitization decision: the name/bytes to put on the wire. */
    public static final class Result {
        public final String skinName;
        public final byte[] skinData;
        public final boolean replaced;

        private Result(String skinName, byte[] skinData, boolean replaced) {
            this.skinName = skinName;
            this.skinData = skinData;
            this.replaced = replaced;
        }
    }

    /**
     * @param playerName display name of the presented player (for the log line)
     * @param skin       the presented player's skin, may be null
     * @return the skin name and image bytes that are safe to send to a 0.14 client
     */
    public static Result sanitize(String playerName, Skin skin) {
        String name = skin != null ? skin.getSkinId() : null;
        byte[] data = skin != null && skin.getSkinData() != null && skin.getSkinData().data != null
                ? skin.getSkinData().data : new byte[0];

        String reason = null;
        if (data.length != Skin.SINGLE_SKIN_SIZE && data.length != Skin.DOUBLE_SKIN_SIZE) {
            reason = "skin data size " + data.length + " is not a 0.14 size (8192/16384)";
        } else if (name == null || !SAFE_SKIN_NAMES.contains(name)) {
            reason = "skin name '" + name + "' is not a 0.14 model name";
        } else {
            String geometry = geometryDefaultName(skin);
            if (geometry != null && !SAFE_GEOMETRY_NAMES.contains(geometry)) {
                reason = "geometry '" + geometry + "' does not exist in 0.14 clients";
            }
        }

        if (reason == null) {
            return new Result(name, data, false);
        }

        byte[] fallback = Skin.NO_PERSONA_SKIN.getSkinData().data;
        Server server = Server.getInstance();
        if (server != null) {
            server.getLogger().warning("[legacy014] sanitized skin of player '" + playerName
                    + "' for legacy viewers: " + reason
                    + " -> default Steve skin (" + DEFAULT_SKIN_NAME + ", " + fallback.length + " bytes)");
        }
        return new Result(DEFAULT_SKIN_NAME, fallback, true);
    }

    /**
     * Extracts the "default" geometry name out of a skin resource patch of the
     * form {"geometry" : {"default" : "NAME"}}. Returns null when the patch
     * carries no readable default geometry (MOT defaults the patch to the
     * custom humanoid geometry, so absence is not treated as a violation).
     */
    private static String geometryDefaultName(Skin skin) {
        String patch = skin.getSkinResourcePatch();
        if (patch == null || patch.isEmpty()) {
            return null;
        }
        int key = patch.indexOf("\"default\"");
        if (key < 0) {
            return null;
        }
        int colon = patch.indexOf(':', key);
        if (colon < 0) {
            return null;
        }
        int open = patch.indexOf('"', colon);
        if (open < 0) {
            return null;
        }
        int close = patch.indexOf('"', open + 1);
        if (close < 0) {
            return null;
        }
        return patch.substring(open + 1, close);
    }
}
