package cn.nukkit.network.protocol;

import cn.nukkit.entity.data.EntityMetadata;
import cn.nukkit.network.protocol.types.PropertySyncData;
import cn.nukkit.utils.Binary;
import lombok.ToString;

/**
 * @author MagicDroidX
 * Nukkit Project
 */
@ToString
public class SetEntityDataPacket extends DataPacket {

    public static final byte NETWORK_ID = ProtocolInfo.SET_ENTITY_DATA_PACKET;

    @Override
    public byte pid() {
        return NETWORK_ID;
    }

    public long eid;
    public EntityMetadata metadata;
    public long frame;
    /**
     * @since v557
     */
    public PropertySyncData syncedProperties = new PropertySyncData(new int[]{}, new float[]{});

    @Override
    public void decode() {
        this.decodeUnsupported();
    }

    @Override
    public void encode() {
        this.reset();
        if (ProtocolInfo.isLegacy014(this.protocol)) {
            // MCPE 0.14.x: big-endian entity id + fixed-dictionary metadata.
            // 0.15.x takes the same layout through its own metadata writer,
            // which appends the lead pair (key 23 = -1, key 24 = 0) the
            // 0.15 client requires; see Legacy015Metadata.
            this.putLong(this.eid);
            this.put(ProtocolInfo.isLegacy015(this.protocol)
                    ? cn.nukkit.network.protocol.v015.Legacy015Metadata.write(this.metadata)
                    : cn.nukkit.network.protocol.v014.Legacy014Metadata.write(this.metadata));
            return;
        }
        if (protocol < ProtocolInfo.v1_2_0) {
            this.putEntityUniqueId(this.eid);
        } else {
            this.putEntityRuntimeId(this.eid);
        }
        this.put(Binary.writeMetadata(gameVersion, this.metadata));
        if (protocol >= ProtocolInfo.v1_16_100) {
            if (protocol >= ProtocolInfo.v1_19_40) {
                this.putUnsignedVarInt(this.syncedProperties.intProperties().length);
                for (int i = 0, len = this.syncedProperties.intProperties().length; i < len; ++i) {
                    this.putUnsignedVarInt(i);
                    this.putVarInt(this.syncedProperties.intProperties()[i]);
                }
                this.putUnsignedVarInt(this.syncedProperties.floatProperties().length);
                for (int i = 0, len = this.syncedProperties.floatProperties().length; i < len; ++i) {
                    this.putUnsignedVarInt(i);
                    this.putLFloat(this.syncedProperties.floatProperties()[i]);
                }
            }
            this.putUnsignedVarLong(this.frame);
        }
    }
}
