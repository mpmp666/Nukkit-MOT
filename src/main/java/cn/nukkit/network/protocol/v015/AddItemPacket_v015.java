package cn.nukkit.network.protocol.v015;

import cn.nukkit.item.Item;
import cn.nukkit.network.protocol.DataPacket;
import cn.nukkit.network.protocol.v014.Legacy014Codec;

/**
 * MCPE 0.15.x AddItemPacket (wire id 0x41): a single item slot in the
 * pre-0.16 slot format the whole 0.15 family kept.
 * <p>
 * The packet appears for the first time in 0.15 (the 0.14 family has no
 * counterpart — the client-side bridge drops it when translating down),
 * as the 0.15 face of the server-side "item added" notification. Nothing
 * in MOT constructs it yet; the class is registered in the 0.15 packet
 * pool so the id is claimed with a correct 0.15 codec instead of the
 * 1.1-era class, whose modern slot format a 0.15 client cannot parse.
 */
public class AddItemPacket_v015 extends DataPacket {

    public Item item;

    @Override
    public byte pid() {
        return ProtocolInfo_v015.ADD_ITEM_PACKET;
    }

    @Override
    public void decode() {
        this.decodeUnsupported();
    }

    @Override
    public void encode() {
        this.reset();
        Legacy014Codec.putSlot(this, this.item);
    }
}
