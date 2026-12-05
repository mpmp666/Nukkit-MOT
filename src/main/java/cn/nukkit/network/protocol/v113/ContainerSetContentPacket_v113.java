package cn.nukkit.network.protocol.v113;

import cn.nukkit.item.Item;
import cn.nukkit.network.protocol.DataPacket;

/**
 * author: MagicDroidX
 * Nukkit Project
 */
public class ContainerSetContentPacket_v113 extends DataPacket_v113 {
    public static final byte NETWORK_ID = ProtocolInfo_v113.CONTAINER_SET_CONTENT_PACKET;

    @Override
    public byte pid() {
        return NETWORK_ID;
    }

    public static final byte SPECIAL_INVENTORY = 0;
    public static final byte SPECIAL_ARMOR = 0x78;
    public static final byte SPECIAL_CREATIVE = 0x79;
    public static final byte SPECIAL_HOTBAR = 0x7a;
    public static final byte SPECIAL_FIXED_INVENTORY = 0x7b;

    public long windowid;
    public long eid;
    public Item[] slots = Item.EMPTY_ARRAY;
    public int[] hotbar = new int[0];

    @Override
    public DataPacket clean() {
        this.slots = Item.EMPTY_ARRAY;
        this.hotbar = new int[0];
        return super.clean();
    }

    @Override
    public void decode() {
        this.windowid = (int) this.getUnsignedVarInt();
        this.eid = this.getEntityUniqueId();
        int count = (int) this.getUnsignedVarInt();
        this.slots = new Item[count];

        for (int s = 0; s < count && !this.feof(); ++s) {
            this.slots[s] = this.getSlot(gameVersion);
        }

        count = (int) this.getUnsignedVarInt();
        this.hotbar = new int[count];
        for (int s = 0; s < count && !this.feof(); ++s) {
            this.hotbar[s] = this.getVarInt();
        }
    }

    @Override
    public void encode() {
        this.reset();
        if (cn.nukkit.network.protocol.ProtocolInfo.isLegacy014(this.protocol)) {
            // MCPE 0.14.x: window id byte, int16 slot count, legacy slots,
            // then (inventory window only) int16 hotbar count + int32 slots.
            this.putByte((byte) this.windowid);
            this.putShort(this.slots.length);
            for (Item slot : this.slots) {
                cn.nukkit.network.protocol.v014.Legacy014Codec.putSlot(this, slot);
            }
            if (this.windowid == SPECIAL_INVENTORY && this.hotbar.length > 0) {
                this.putShort(this.hotbar.length);
                for (int slot : this.hotbar) {
                    this.putInt(slot);
                }
            } else {
                this.putShort(0);
            }
            return;
        }
        this.putUnsignedVarInt(this.windowid);
        this.putEntityUniqueId(this.eid);
        this.putUnsignedVarInt(this.slots.length);
        for (Item slot : this.slots) {
            this.putSlot(gameVersion, slot);
        }

        if (this.windowid == SPECIAL_INVENTORY && this.hotbar.length > 0) {
            this.putUnsignedVarInt(this.hotbar.length);
            for (int slot : this.hotbar) {
                this.putVarInt(slot);
            }
        } else {
            this.putUnsignedVarInt(0);
        }
    }

    @Override
    public ContainerSetContentPacket_v113 clone() {
        ContainerSetContentPacket_v113 pk = (ContainerSetContentPacket_v113) super.clone();
        pk.slots = this.slots.clone();
        return pk;
    }
}
