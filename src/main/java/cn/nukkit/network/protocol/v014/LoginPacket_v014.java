package cn.nukkit.network.protocol.v014;

import cn.nukkit.GameVersion;
import cn.nukkit.entity.data.Skin;
import cn.nukkit.network.protocol.LoginPacket;

import java.nio.charset.StandardCharsets;

/**
 * MCPE 0.14.x LoginPacket (wire id 0x8f).
 * <p>
 * The 0.14 login predates the JWT login chain entirely: the packet carries the
 * username, the client protocol (twice), the client id, the client UUID, the
 * server address it dialed, a client secret and the raw legacy skin, all with
 * big-endian fixed-width fields and uint16-length-prefixed strings.
 * <p>
 * The field layout follows the Nukkit-Retro implementation of the same packet
 * (its pre-0.15 branch), which is licensed under the GNU Lesser General Public
 * License v3, the same license as this project.
 */
public class LoginPacket_v014 extends LoginPacket {

    // pid() intentionally stays ProtocolInfo.LOGIN_PACKET (the modern id):
    // Player dispatches on it, and the 0.14 wire id (0x8f) is bound to this
    // class through the protocol-70 packet pool registration instead.

    public int clientProtocol;
    public String serverAddress;
    public String clientSecret;

    @Override
    public void decode() {
        this.username = this.getLegacyString();
        this.clientProtocol = this.getInt();
        this.getInt(); // secondary protocol field, always mirrors the primary one in 0.14
        this.clientId = this.getLong();
        this.clientUUID = this.getUUID();
        this.serverAddress = this.getLegacyString();
        this.clientSecret = this.getLegacyString();
        this.skin = this.decodeLegacySkin();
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

    private String getLegacyString() {
        int length = this.getShort() & 0xffff;
        return new String(this.get(length), StandardCharsets.UTF_8);
    }

    /**
     * 0.14 skin layout: a uint16-prefixed model name followed by the raw RGBA
     * skin bytes (64x32 or 64x64), in some builds with an extra short/int
     * length prefix in front of the bytes. Mirrors the size-based dispatch of
     * the Nukkit-Retro legacy skin decoder; falls back to the default skin
     * when the payload does not match any known layout.
     */
    private static Skin defaultSkin() {
        Skin skin = new Skin();
        skin.setGeometryData(Skin.STEVE_GEOMETRY);
        skin.setGeometryName("geometry.humanoid.custom");
        skin.setSkinId("Standard_Custom");
        skin.setSkinData(Skin.NO_PERSONA_SKIN.getSkinData().data);
        return skin;
    }

    private Skin decodeLegacySkin() {
        if (this.feof()) {
            return defaultSkin();
        }

        String skinModel = this.getLegacyString();
        int remaining = Math.max(0, this.getCount() - this.getOffset());

        byte[] skinData = null;
        if (remaining == Skin.SINGLE_SKIN_SIZE || remaining == Skin.DOUBLE_SKIN_SIZE) {
            skinData = this.get(remaining);
        } else if (remaining == Skin.SINGLE_SKIN_SIZE + 2 || remaining == Skin.DOUBLE_SKIN_SIZE + 2) {
            int skinLength = this.getShort() & 0xffff;
            if (skinLength <= this.getCount() - this.getOffset()) {
                skinData = this.get(skinLength);
            }
        } else if (remaining == Skin.SINGLE_SKIN_SIZE + 4 || remaining == Skin.DOUBLE_SKIN_SIZE + 4) {
            int skinLength = this.getInt();
            if (skinLength >= 0 && skinLength <= this.getCount() - this.getOffset()) {
                skinData = this.get(skinLength);
            }
        } else if (remaining > 2) {
            int skinLength = this.getShort() & 0xffff;
            if (skinLength > 0 && skinLength <= this.getCount() - this.getOffset()) {
                skinData = this.get(skinLength);
            }
        }

        if (skinData == null || (skinData.length != Skin.SINGLE_SKIN_SIZE && skinData.length != Skin.DOUBLE_SKIN_SIZE)) {
            return defaultSkin();
        }

        Skin skin = defaultSkin();
        skin.setSkinData(skinData);
        if (skinModel != null && !skinModel.isEmpty()) {
            skin.setSkinId(skinModel);
        }
        return skin;
    }
}
