package cn.nukkit.network.protocol;

import cn.nukkit.entity.data.EntityMetadata;
import cn.nukkit.item.Item;
import cn.nukkit.utils.Binary;
import lombok.ToString;

/**
 * @author MagicDroidX
 * Nukkit Project
 */
@ToString
public class AddItemEntityPacket extends DataPacket {

    public static final byte NETWORK_ID = ProtocolInfo.ADD_ITEM_ENTITY_PACKET;

    @Override
    public byte pid() {
        return NETWORK_ID;
    }

    public long entityUniqueId;
    public long entityRuntimeId;
    public Item item;
    public float x;
    public float y;
    public float z;
    public float speedX;
    public float speedY;
    public float speedZ;
    public EntityMetadata metadata = new EntityMetadata();
    public boolean isFromFishing = false;

    @Override
    public void decode() {
        this.decodeUnsupported();
    }

    @Override
    public void encode() {
        this.reset();
        if (ProtocolInfo.isLegacy014(this.protocol)) {
            // MCPE 0.14.x: big-endian runtime id, legacy slot, then
            // big-endian position and motion floats (no metadata).
            this.putLong(this.entityRuntimeId);
            cn.nukkit.network.protocol.v014.Legacy014Codec.putSlot(this, this.item);
            this.putFloat(this.x);
            this.putFloat(this.y);
            this.putFloat(this.z);
            this.putFloat(this.speedX);
            this.putFloat(this.speedY);
            this.putFloat(this.speedZ);
            return;
        }
        this.putEntityUniqueId(this.entityUniqueId);
        if (protocol < ProtocolInfo.v1_2_0) {
            this.putEntityUniqueId(this.entityRuntimeId);
        } else {
            this.putEntityRuntimeId(this.entityRuntimeId);
        }
        this.putSlot(gameVersion, this.item);
        this.putVector3f(this.x, this.y, this.z);
        this.putVector3f(this.speedX, this.speedY, this.speedZ);
        if (protocol >= ProtocolInfo.v1_2_0) {
            this.put(Binary.writeMetadata(gameVersion, metadata));
        }
        if (protocol >= 223) {
            this.putBoolean(this.isFromFishing);
        }
    }
}
