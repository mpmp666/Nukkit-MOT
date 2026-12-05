package cn.nukkit.network.protocol.v113;

import cn.nukkit.item.Item;

/**
 * author: MagicDroidX
 * Nukkit Project
 */
public class ContainerSetSlotPacket_v113 extends DataPacket_v113 {
    public static final byte NETWORK_ID = ProtocolInfo_v113.CONTAINER_SET_SLOT_PACKET;

    @Override
    public byte pid() {
        return NETWORK_ID;
    }

    public int windowid;
    public int slot;
    public int hotbarSlot;
    public Item item;
    public int selectedSlot;

    @Override
    public void decode() {
        if (cn.nukkit.network.protocol.ProtocolInfo.isLegacy014(this.protocol)) {
            // MCPE 0.14.x (PocketMine-MP ground truth): window byte, int16
            // slot, int16 hotbar slot, legacy slot.
            this.windowid = this.getByte();
            this.slot = this.getShort();
            this.hotbarSlot = this.getShort();
            this.item = cn.nukkit.network.protocol.v014.Legacy014Codec.getSlot(this);
            this.selectedSlot = this.hotbarSlot;
            return;
        }
        this.windowid = this.getByte();
        this.slot = this.getVarInt();
        this.hotbarSlot = this.getVarInt();
        this.item = this.getSlot(gameVersion);
        this.selectedSlot = this.getByte();
    }

    @Override
    public void encode() {
        this.reset();
        if (cn.nukkit.network.protocol.ProtocolInfo.isLegacy014(this.protocol)) {
            // MCPE 0.14.x: window byte, int16 slots, legacy slot
            this.putByte((byte) this.windowid);
            this.putShort(this.slot);
            this.putShort(this.hotbarSlot);
            cn.nukkit.network.protocol.v014.Legacy014Codec.putSlot(this, this.item);
            return;
        }
        this.putByte((byte) this.windowid);
        this.putVarInt(this.slot);
        this.putVarInt(this.hotbarSlot);
        this.putSlot(gameVersion, this.item);
        this.putByte((byte) this.selectedSlot);
    }
}
