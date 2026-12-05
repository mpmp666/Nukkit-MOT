package cn.nukkit.network.protocol;

import lombok.ToString;

/**
 * @author Nukkit Project Team
 */
@ToString
public class SetDifficultyPacket extends DataPacket {

    public static final byte NETWORK_ID = ProtocolInfo.SET_DIFFICULTY_PACKET;

    public int difficulty;

    @Override
    public void decode() {
        if (ProtocolInfo.isLegacy014(this.protocol)) {
            this.difficulty = this.getInt();
            return;
        }
        this.difficulty = (int) this.getUnsignedVarInt();
    }

    @Override
    public void encode() {
        this.reset();
        if (ProtocolInfo.isLegacy014(this.protocol)) {
            this.putInt(this.difficulty);
            return;
        }
        this.putUnsignedVarInt(this.difficulty);
    }

    @Override
    public byte pid() {
        return NETWORK_ID;
    }
}
