package cn.nukkit.network.protocol;

import cn.nukkit.item.Item;
import lombok.ToString;

/**
 * @author MagicDroidX
 * Nukkit Project
 */
@ToString
public class MobEquipmentPacket extends DataPacket {

    public static final byte NETWORK_ID = ProtocolInfo.MOB_EQUIPMENT_PACKET;

    @Override
    public byte pid() {
        return NETWORK_ID;
    }

    public long eid;
    public Item item;
    public int inventorySlot;
    public int hotbarSlot;
    public int windowId;

    @Override
    public void decode() {
        if (ProtocolInfo.isLegacy014(this.protocol)) {
            // MCPE 0.14.x (PocketMine-MP ground truth): big-endian entity id,
            // legacy slot, inventory slot byte, selected (hotbar) slot byte.
            this.eid = this.getLong();
            this.item = cn.nukkit.network.protocol.v014.Legacy014Codec.getSlot(this);
            this.inventorySlot = this.getByte();
            this.hotbarSlot = this.getByte();
            this.windowId = 0;
            return;
        }
        this.eid = this.getEntityRuntimeId();
        this.item = this.getNetworkItemStackDescriptor(this.gameVersion);
        this.inventorySlot = this.getByte();
        this.hotbarSlot = this.getByte();
        this.windowId = this.getByte();
    }

    @Override
    public void encode() {
        this.reset();
        if (ProtocolInfo.isLegacy014(this.protocol)) {
            // MCPE 0.14.x: big-endian entity id, legacy slot, slot bytes
            this.putLong(this.eid);
            cn.nukkit.network.protocol.v014.Legacy014Codec.putSlot(this, this.item);
            this.putByte((byte) this.inventorySlot);
            this.putByte((byte) this.hotbarSlot);
            return;
        }
        this.putEntityRuntimeId(this.eid);
        this.putNetworkItemStackDescriptor(gameVersion, this.item);
        this.putByte((byte) this.inventorySlot);
        this.putByte((byte) this.hotbarSlot);
        this.putByte((byte) this.windowId);
    }
}
