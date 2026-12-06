package cn.nukkit.network.process.processor.v113;

import cn.nukkit.GameVersion;
import cn.nukkit.Player;
import cn.nukkit.PlayerHandle;
import cn.nukkit.Server;
import cn.nukkit.event.player.PlayerDropItemEvent;
import cn.nukkit.inventory.PlayerInventory;
import cn.nukkit.item.Item;
import cn.nukkit.math.Vector3;
import cn.nukkit.network.process.DataPacketProcessor;
import cn.nukkit.network.protocol.DataPacket;
import cn.nukkit.network.protocol.ProtocolInfo;
import cn.nukkit.network.protocol.v113.DropItemPacket_v113;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

/**
 * @author LT_Name
 */
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DropItemProcessor_v113 extends DataPacketProcessor<DropItemPacket_v113> {

    public static final DropItemProcessor_v113 INSTANCE = new DropItemProcessor_v113();

    @Override
    public void handle(@NotNull PlayerHandle playerHandle, @NotNull DropItemPacket_v113 pk) {
        Player player = playerHandle.player;
        if (!player.spawned || !player.isAlive() || pk.item.getId() <= 0) {
            return;
        }

        PlayerInventory inventory = player.getInventory();

        // Round 18-A: align with PM (MPMPESCore Player.php DROP_ITEM_PACKET).
        // The client declaration is only a locator: if it is not found in the
        // inventory under the standard contains() equality (damage + compound
        // tag), reject the drop and resync. Never fall back to the held item:
        // a tagless declaration can never match a tagged (enchanted/named)
        // record, and the old fallback dropped whatever happened to be in
        // hand (or fired an AIR drop event) while the intended item stayed.
        if (!inventory.contains(pk.item)) {
            inventory.sendContents(player);
            return;
        }

        int slot = inventory.first(pk.item);
        if (slot == -1) {
            inventory.sendContents(player);
            return;
        }

        // Operate on the server-side record, never on the client declaration:
        // the record carries the authoritative count and compound tag.
        // getItem() returns a clone, so it stays intact across removeItem().
        Item item = inventory.getItem(slot);

        PlayerDropItemEvent dropItemEvent = new PlayerDropItemEvent(player, item);
        Server.getInstance().getPluginManager().callEvent(dropItemEvent);
        if (dropItemEvent.isCancelled()) {
            inventory.sendContents(player);
            return;
        }

        if (!player.isCreative()) {
            Item[] leftover = inventory.removeItem(item);
            if (leftover.length > 0) {
                inventory.sendContents(player);
                return;
            }
        }
        Vector3 motion = player.getDirectionVector().multiply(0.4);

        player.level.dropItem(player.add(0, 1.3, 0), item, motion, 40);

        player.setUsingItem(false);
    }

    @Override
    public int getPacketId() {
        return ProtocolInfo.toNewProtocolID(DropItemPacket_v113.NETWORK_ID);
    }

    @Override
    public Class<? extends DataPacket> getPacketClass() {
        return DropItemPacket_v113.class;
    }

    @Override
    public boolean isSupported(GameVersion gameVersion) {
        return gameVersion.getProtocol() < ProtocolInfo.v1_2_0;
    }
}
