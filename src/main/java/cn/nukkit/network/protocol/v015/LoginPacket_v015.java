package cn.nukkit.network.protocol.v015;

import cn.nukkit.GameVersion;
import cn.nukkit.entity.data.Skin;
import cn.nukkit.network.protocol.LoginPacket;
import cn.nukkit.utils.Zlib;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

/**
 * MCPE 0.15.x LoginPacket (wire id 0x01).
 * <p>
 * The 0.15 login is the first JWT-era login: after the packet id the wire
 * carries the client protocol (big-endian int32), a big-endian int32 length
 * and a zlib blob holding exactly two little-endian-int32-length-prefixed
 * segments: the certificate chain JSON ({@code {"chain":[jwt, ...]}}) and
 * the client-data JWT. Username and client UUID come from the chain's
 * {@code extraData}; client id, dialed server address and the skin come
 * from the client-data JWT. The layout follows the production decoder of
 * the Genisys lineage ({@code LoginPacket::decode015} in the user's own
 * MPMPESCore, which served 0.15 clients), cross-checked against the
 * 0.15.10 client's own packet census.
 * <p>
 * No signature verification happens here, matching the Genisys posture and
 * this server's {@code xbox-auth=off} operation. To let the stock login
 * flow verify the chain with its own machinery, {@link #decode()} replaces
 * this packet's buffer with the inflated blob: from that point the buffer
 * is byte-for-byte the {@code [LInt chain][LInt skin]} form
 * {@code ClientChainData} parses for modern clients, so Player's standard
 * verification path (and its offline-identity derivation) applies to 0.15
 * logins unchanged. The {@code skin} object Player continues with is built
 * here from the client-data JWT, mirroring the pre-1.13 branch of the
 * modern {@link LoginPacket} skin decoder.
 */
public class LoginPacket_v015 extends LoginPacket {

    // pid() intentionally stays ProtocolInfo.LOGIN_PACKET (the modern id):
    // Player dispatches on it, and the 0.15 wire id (0x01) is bound to this
    // class through the protocol-84 packet pool registration instead.

    private static final Gson GSON = new Gson();

    public int clientProtocol;
    public String serverAddress;

    @Override
    public void decode() {
        this.clientProtocol = this.getInt();
        this.username = "";
        this.skin = defaultSkin();
        if (!cn.nukkit.network.protocol.ProtocolInfo.isLegacy015(this.clientProtocol)) {
            // Not a 0.15-family login (can only arrive on a mis-sniffed
            // session): leave the identity empty; Player closes the login
            // as an unsupported protocol before anything consumes it.
            return;
        }
        try {
            int compressedLength = this.getInt();
            byte[] inflated = Zlib.inflate(this.get(compressedLength), 3145728);
            // The buffer swap is load-bearing: Player's login verification
            // re-parses getBuffer() as [LInt chain][LInt skin].
            this.setBuffer(inflated, 0);
            this.decodeChainSegment();
            this.decodeSkinSegment();
        } catch (Exception e) {
            // Malformed blob: keep the empty identity/default skin. The
            // verification path re-parses the raw buffer itself and Player
            // rejects the login through its normal invalid-login handling.
        }
    }

    @Override
    public void encode() {
        this.encodeUnsupported();
    }

    @Override
    public int getProtocol() {
        return this.clientProtocol;
    }

    @Override
    public GameVersion getGameVersion() {
        return GameVersion.byProtocol(this.clientProtocol, false);
    }

    private void decodeChainSegment() {
        int length = this.getLInt();
        if (length <= 0 || length > this.getCount() - this.getOffset()) {
            return;
        }
        JsonObject chainObject = GSON.fromJson(new String(this.get(length), StandardCharsets.UTF_8), JsonObject.class);
        if (chainObject == null || !chainObject.has("chain")) {
            return;
        }
        JsonArray chain = chainObject.getAsJsonArray("chain");
        for (JsonElement element : chain) {
            JsonObject payload = decodeJwtPayload(element.getAsString());
            if (payload == null || !payload.has("extraData")) {
                continue;
            }
            JsonObject extraData = payload.getAsJsonObject("extraData");
            if (extraData.has("displayName")) {
                this.username = extraData.get("displayName").getAsString();
            }
            if (extraData.has("identity")) {
                try {
                    this.clientUUID = UUID.fromString(extraData.get("identity").getAsString());
                } catch (IllegalArgumentException ignored) {
                    // The verified copy Player continues with derives the
                    // offline identity itself; a malformed wire UUID is
                    // not fatal here.
                }
            }
        }
    }

    private void decodeSkinSegment() {
        if (this.feof()) {
            return;
        }
        int length = this.getLInt();
        if (length <= 0 || length > this.getCount() - this.getOffset()) {
            return;
        }
        JsonObject skinToken = decodeJwtPayload(new String(this.get(length), StandardCharsets.UTF_8));
        if (skinToken == null) {
            return;
        }
        if (skinToken.has("ClientRandomId")) {
            this.clientId = skinToken.get("ClientRandomId").getAsLong();
        }
        if (skinToken.has("ServerAddress")) {
            this.serverAddress = skinToken.get("ServerAddress").getAsString();
        }
        Skin decoded = new Skin();
        if (skinToken.has("SkinId")) {
            decoded.setSkinId(skinToken.get("SkinId").getAsString());
        }
        if (skinToken.has("SkinData")) {
            decoded.setSkinData(Base64.getDecoder().decode(skinToken.get("SkinData").getAsString()));
        }
        if (skinToken.has("CapeData")) {
            decoded.setCapeData(Base64.getDecoder().decode(skinToken.get("CapeData").getAsString()));
        }
        if (skinToken.has("SkinGeometryName")) {
            decoded.setGeometryName(skinToken.get("SkinGeometryName").getAsString());
        }
        if (skinToken.has("SkinGeometry")) {
            decoded.setGeometryData(new String(Base64.getDecoder()
                    .decode(skinToken.get("SkinGeometry").getAsString()), StandardCharsets.UTF_8));
        } else {
            decoded.setGeometryData(Skin.STEVE_GEOMETRY_OLD);
        }
        this.skin = decoded;
    }

    /**
     * Decodes a JWT's payload segment. The 0.15 client emits base64url
     * segments without padding; fall back to the standard alphabet so both
     * forms parse (the Genisys decoder was equally tolerant).
     */
    private static JsonObject decodeJwtPayload(String token) {
        if (token == null) {
            return null;
        }
        String[] parts = token.split("\\.");
        if (parts.length < 2) {
            return null;
        }
        byte[] payload;
        try {
            payload = Base64.getUrlDecoder().decode(parts[1]);
        } catch (IllegalArgumentException e) {
            try {
                payload = Base64.getDecoder().decode(parts[1]);
            } catch (IllegalArgumentException e2) {
                return null;
            }
        }
        try {
            return GSON.fromJson(new String(payload, StandardCharsets.UTF_8), JsonObject.class);
        } catch (Exception e) {
            return null;
        }
    }

    private static Skin defaultSkin() {
        Skin skin = new Skin();
        skin.setGeometryData(Skin.STEVE_GEOMETRY);
        skin.setGeometryName("geometry.humanoid.custom");
        skin.setSkinId("Standard_Custom");
        skin.setSkinData(Skin.NO_PERSONA_SKIN.getSkinData().data);
        return skin;
    }
}
