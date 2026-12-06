package cn.nukkit.network.protocol;

import lombok.ToString;

/**
 * @author Nukkit Project Team
 */
@ToString
public class AddPaintingPacket extends DataPacket {

    public static final byte NETWORK_ID = ProtocolInfo.ADD_PAINTING_PACKET;

    public long entityUniqueId;
    public long entityRuntimeId;
    public float x;
    public float y;
    public float z;
    public int direction;
    public String title;

    @Override
    public void decode() {
        this.decodeUnsupported();
    }

    @Override
    public void encode() {
        this.reset();
        if (ProtocolInfo.isLegacy014(this.protocol)) {
            // MCPE 0.14.x: big-endian runtime id, int32 block coords,
            // int32 direction, uint16-prefixed title. The title is
            // resolved by name against the client's own motive table, so
            // a modern (1.21-generation) motive goes out under its classic
            // stand-in (round 13); the entity keeps its real motive.
            this.putLong(this.entityRuntimeId);
            this.putInt((int) this.x);
            this.putInt((int) this.y);
            this.putInt((int) this.z);
            this.putInt(this.direction);
            String title = this.title;
            cn.nukkit.network.protocol.v014.LegacyVersionProfile profile =
                    cn.nukkit.network.protocol.v014.LegacyVersionProfile.forProtocol(this.protocol);
            if (profile != null) {
                title = profile.paintingMotiveFor(title);
            }
            cn.nukkit.network.protocol.v014.Legacy014Codec.putString(this, title);
            return;
        }
        this.putEntityUniqueId(this.entityUniqueId);
        if (protocol < ProtocolInfo.v1_2_0) {
            this.putEntityUniqueId(this.entityRuntimeId);
        } else {
            this.putEntityRuntimeId(this.entityRuntimeId);
        }
        if (protocol < 361) {
            this.putBlockVector3((int) this.x, (int) this.y, (int) this.z);
        } else {
            this.putVector3f(this.x, this.y, this.z);
        }
        this.putVarInt(this.direction);
        this.putString(this.title);
    }

    @Override
    public byte pid() {
        return NETWORK_ID;
    }
}
