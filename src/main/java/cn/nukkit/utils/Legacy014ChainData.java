package cn.nukkit.utils;

import cn.nukkit.network.protocol.v014.LoginPacket_v014;
import com.google.gson.JsonObject;

import java.util.UUID;

/**
 * LoginChainData backed by a decoded MCPE 0.14.x LoginPacket.
 * <p>
 * 0.14 logins predate the JWT chain: there is no signature to verify and no
 * Xbox authentication. The identity presented here is exactly what the client
 * sent on the wire (username, client UUID, client id, dialed server address);
 * as with any unauthenticated login, Player derives the effective offline
 * identity from the verified name via
 * {@link LoginChainData#getClientUUID(String)}.
 */
public final class Legacy014ChainData implements LoginChainData {

    private final String username;
    private final UUID clientUUID;
    private final long clientId;
    private final String serverAddress;
    private final String gameVersion;

    public Legacy014ChainData(LoginPacket_v014 packet) {
        this.username = packet.username;
        this.clientUUID = packet.clientUUID;
        this.clientId = packet.clientId;
        this.serverAddress = packet.serverAddress;
        this.gameVersion = packet.getGameVersion() != null ? packet.getGameVersion().toString() : "0.14.3";
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public UUID getClientUUID() {
        return clientUUID;
    }

    @Override
    public String getMinecraftId() {
        return "";
    }

    @Override
    public String getIdentityPublicKey() {
        return null;
    }

    @Override
    public long getClientId() {
        return clientId;
    }

    @Override
    public String getServerAddress() {
        return serverAddress;
    }

    @Override
    public String getDeviceModel() {
        return "";
    }

    @Override
    public int getDeviceOS() {
        return 1; // Android, the platform the 0.14.x reference clients run on
    }

    @Override
    public String getDeviceId() {
        return "";
    }

    @Override
    public String getGameVersion() {
        return gameVersion;
    }

    @Override
    public int getGuiScale() {
        return 0;
    }

    @Override
    public String getLanguageCode() {
        return "en_US";
    }

    @Override
    public String getXUID() {
        return "";
    }

    @Override
    public boolean isXboxAuthed() {
        return false;
    }

    @Override
    public int getCurrentInputMode() {
        return 0;
    }

    @Override
    public int getDefaultInputMode() {
        return 0;
    }

    @Override
    public String getCapeData() {
        return "";
    }

    @Override
    public int getUIProfile() {
        return 0;
    }

    @Override
    public String getWaterdogXUID() {
        return null;
    }

    @Override
    public String getWaterdogIP() {
        return null;
    }

    @Override
    public String getViaProxyAuthToken() {
        return null;
    }

    @Override
    public JsonObject getRawData() {
        return new JsonObject();
    }

    @Override
    public String getTitleId() {
        return "";
    }
}
