package cn.nukkit.network.protocol;

import lombok.ToString;

/**
 * @author MagicDroidX
 * Nukkit Project
 */
@ToString
public class SetPlayerGameTypePacket extends DataPacket {

    public static final byte NETWORK_ID = ProtocolInfo.SET_PLAYER_GAME_TYPE_PACKET;

    @Override
    public byte pid() {
        return NETWORK_ID;
    }

    public int gamemode;

    @Override
    public void decode() {
        if (ProtocolInfo.isLegacy014(this.protocol)) {
            this.gamemode = this.getInt();
            return;
        }
        this.gamemode = this.getVarInt();
    }

    @Override
    public void encode() {
        this.reset();
        if (ProtocolInfo.isLegacy014(this.protocol)) {
            this.putInt(this.gamemode);
            return;
        }
        this.putVarInt(this.gamemode);
    }
}
