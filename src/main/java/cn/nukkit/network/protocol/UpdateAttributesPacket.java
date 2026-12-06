package cn.nukkit.network.protocol;

import cn.nukkit.entity.Attribute;
import lombok.ToString;

/**
 * @author Nukkit Project Team
 */
@ToString
public class UpdateAttributesPacket extends DataPacket {

    public static final byte NETWORK_ID = ProtocolInfo.UPDATE_ATTRIBUTES_PACKET;

    public Attribute[] entries;
    public long entityId;
    public long frame;

    @Override
    public byte pid() {
        return NETWORK_ID;
    }

    @Override
    public void decode() {
        this.decodeUnsupported();
    }

    @Override
    public void encode() {
        this.reset();
        if (ProtocolInfo.isLegacy014(this.protocol)) {
            // MCPE 0.14.x / 0.15.x: big-endian entity id, uint16 count, then
            // per entry big-endian float min/max/value and a uint16-prefixed
            // name. The name goes through the legacy attribute-name table
            // (round 13): these clients only know the pre-0.16 names and
            // silently drop entries named in the minecraft: namespace.
            this.putLong(this.entityId);
            if (this.entries == null) {
                this.putShort(0);
            } else {
                this.putShort(this.entries.length);
                for (Attribute entry : this.entries) {
                    this.putFloat(entry.getMinValue());
                    this.putFloat(entry.getMaxValue());
                    this.putFloat(entry.getValue());
                    cn.nukkit.network.protocol.v014.Legacy014Codec.putString(this,
                            cn.nukkit.network.protocol.v014.Legacy014Codec.toLegacyAttributeName(entry.getName()));
                }
            }
            return;
        }
        if (protocol < ProtocolInfo.v1_2_0) {
            this.putEntityUniqueId(this.entityId);

            if (this.entries == null) {
                this.putUnsignedVarInt(0);
            } else {
                this.putUnsignedVarInt(this.entries.length);
                for (Attribute entry : this.entries) {
                    this.putLFloat(entry.getMinValue());
                    this.putLFloat(entry.getMaxValue());
                    this.putLFloat(entry.getValue());
                    this.putLFloat(entry.getDefaultValue());
                    this.putString(entry.getName());
                }
            }
            return;
        }

        this.putEntityRuntimeId(this.entityId);

        if (this.entries == null) {
            this.putUnsignedVarInt(0);
        } else {
            this.putUnsignedVarInt(this.entries.length);
            for (Attribute entry : this.entries) {
                this.putLFloat(entry.getMinValue());
                this.putLFloat(entry.getMaxValue());
                this.putLFloat(entry.getValue());
                if (protocol >= ProtocolInfo.v1_21_30) {
                    this.putLFloat(entry.getMinValue()); // defaultMinValue
                    this.putLFloat(entry.getMaxValue()); // defaultMaxValue
                }
                this.putLFloat(entry.getDefaultValue());
                this.putString(entry.getName());
                if (protocol >= ProtocolInfo.v1_19_20) {
                    this.putUnsignedVarInt(0); // Modifiers
                }
            }
        }

        if (protocol >= ProtocolInfo.v1_16_100) {
            this.putUnsignedVarInt(this.frame);
        }
    }
}
