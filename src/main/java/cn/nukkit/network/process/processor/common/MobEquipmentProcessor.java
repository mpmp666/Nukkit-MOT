package cn.nukkit.network.process.processor.common;

import cn.nukkit.GameVersion;
import cn.nukkit.Player;
import cn.nukkit.PlayerHandle;
import cn.nukkit.inventory.Inventory;
import cn.nukkit.inventory.PlayerInventory;
import cn.nukkit.item.Item;
import cn.nukkit.network.process.DataPacketProcessor;
import cn.nukkit.network.process.UsingItemReceive;
import cn.nukkit.network.protocol.DataPacket;
import cn.nukkit.network.protocol.MobEquipmentPacket;
import cn.nukkit.network.protocol.ProtocolInfo;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

/**
 * @author LT_Name
 */
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MobEquipmentProcessor extends DataPacketProcessor<MobEquipmentPacket> {

    public static final MobEquipmentProcessor INSTANCE = new MobEquipmentProcessor();

    @Override
    public void handle(@NotNull PlayerHandle playerHandle, @NotNull MobEquipmentPacket pk) {
        Player player = playerHandle.player;

        if (!player.spawned || !player.isAlive()) {
            return;
        }

        Inventory inv = player.getWindowById(pk.windowId);

        if (inv == null) {
            player.getServer().getLogger().debug(player.getName() + " has no open container with window ID " + pk.windowId);
            // A reply can arrive after its window closed. It cannot change an inventory.
            return;
        }

        if (inv instanceof PlayerInventory playerInventory && ProtocolInfo.isLegacy014(player.protocol)) {
            this.handleLegacy014(player, playerInventory, pk);
            return;
        }

        Item item = inv.getItem(pk.hotbarSlot);

        if (!item.equals(pk.item, false, true)) {
            Item fixItem = Item.get(item.getId(), item.getDamage(), item.getCount(), item.getCompoundTag());
            if (fixItem.equals(pk.item, false, true)) {
                inv.setItem(pk.hotbarSlot, fixItem);
            } else {
                player.getServer().getLogger().debug(player.getName() + ": Tried to equip " + pk.item + " but have " + fixItem + " in target slot");
                inv.sendContents(player);
            }
        }

        if (inv instanceof PlayerInventory) {
            PlayerInventory playerInventory = (PlayerInventory) inv;
            int previousHeldIndex = playerInventory.getHeldItemIndex();
            playerInventory.equipItem(pk.hotbarSlot);
            if (UsingItemReceive.shouldClearUsingOnMobEquipment(player.isJavaClient(), player.isUsingItem(), previousHeldIndex, pk.hotbarSlot)) {
                player.setUsingItem(false);
            }
        } else {
            player.setUsingItem(false);
        }
    }

    /**
     * Round 12: MCPE 0.14 handling (PocketMine ground truth). The 0.14 client
     * does not move items when it "takes" one from the inventory screen: it
     * re-points the selected hotbar position's link at the tapped inventory
     * slot and reports that here. {@code inventorySlot} is a window number
     * (real slot + 9; the values 0x28, 0 and 255 mean an empty hand) and
     * {@code hotbarSlot} is the hotbar position (0-8). Validation runs
     * against the server-side record at the real slot; only a genuine
     * mismatch earns the client a full resync.
     */
    private void handleLegacy014(Player player, PlayerInventory inv, MobEquipmentPacket pk) {
        int windowSlot = pk.inventorySlot;
        int realSlot = (windowSlot == 0x28 || windowSlot == 0 || windowSlot == 255) ? -1 : windowSlot - 9;
        int selectedSlot = pk.hotbarSlot;

        if (realSlot == -1) {
            this.handleLegacy014EmptyHand(player, inv, selectedSlot);
            return;
        }

        if (realSlot < 0 || realSlot >= inv.getSize()) {
            inv.sendContents(player);
            return;
        }

        if (player.isCreative()) {
            this.handleLegacy014Creative(player, inv, pk, realSlot, selectedSlot);
            return;
        }

        // Survival: the server-side record at the real slot is authoritative.
        Item serverItem = inv.getItem(realSlot);
        if (!serverItem.equals(pk.item, false, true)) {
            Item fixItem = Item.get(serverItem.getId(), serverItem.getDamage(), serverItem.getCount(), serverItem.getCompoundTag());
            if (fixItem.equals(pk.item, false, true)) {
                inv.setItem(realSlot, fixItem);
            } else {
                player.getServer().getLogger().debug(player.getName() + ": Tried to equip " + pk.item + " but have " + fixItem + " in target slot");
                inv.sendContents(player);
                return;
            }
        }

        if (selectedSlot < 0 || selectedSlot >= inv.getHotbarSize()) {
            inv.sendContents(player);
            return;
        }

        int previousHeldIndex = inv.getHeldItemIndex();
        inv.setHeldItemIndex(selectedSlot, false);
        inv.setHeldItemSlotLegacy014(realSlot);
        if (UsingItemReceive.shouldClearUsingOnMobEquipment(player.isJavaClient(), player.isUsingItem(), previousHeldIndex, selectedSlot)) {
            player.setUsingItem(false);
        }
    }

    /**
     * Round 12: the empty-hand form of the 0.14 equip report (slot byte
     * 0x28/0/255/0). Survival links the selected position to -1; creative
     * moves the held position to a position whose link is already empty
     * (PocketMine semantics for both).
     */
    private void handleLegacy014EmptyHand(Player player, PlayerInventory inv, int selectedSlot) {
        if (player.isCreative()) {
            for (int i = 0; i < inv.getHotbarSize(); i++) {
                if (inv.getHotbarSlotIndex(i) == -1) {
                    inv.setHeldItemIndex(i);
                    return;
                }
            }
            inv.sendContents(player);
            return;
        }

        if (selectedSlot < 0 || selectedSlot >= inv.getHotbarSize()) {
            inv.sendContents(player);
            return;
        }

        int previousHeldIndex = inv.getHeldItemIndex();
        inv.setHeldItemIndex(selectedSlot, false);
        inv.setHeldItemSlotLegacy014(-1);
        if (UsingItemReceive.shouldClearUsingOnMobEquipment(player.isJavaClient(), player.isUsingItem(), previousHeldIndex, selectedSlot)) {
            player.setUsingItem(false);
        }
    }

    /**
     * Round 12: creative form of the 0.14 equip report. The packet item is
     * authoritative, but it must be a creative-list item — or an item that
     * genuinely sits at the claimed real slot (the MPMPESCore extension,
     * e.g. for filled maps). The item is copied into the selected hotbar
     * position's backing slot and the position is linked at it, as
     * PocketMine did.
     */
    private void handleLegacy014Creative(Player player, PlayerInventory inv, MobEquipmentPacket pk, int realSlot, int selectedSlot) {
        // Fix D ride-along (fix12 review F2): MPMPESCore's extension check is
        // equals(item, !item->isTool()) — tools are exempt from the damage
        // check, so a damaged tool genuinely in the inventory still equips.
        // deepEquals() here was stricter than PM and rejected those.
        boolean allowed = Item.getCreativeItemIndex(player.getGameVersion(), pk.item) != -1
                || inv.getItem(realSlot).equals(pk.item, !pk.item.isTool());
        if (!allowed || selectedSlot < 0 || selectedSlot >= inv.getHotbarSize()) {
            inv.sendContents(player);
            return;
        }

        int previousHeldIndex = inv.getHeldItemIndex();
        inv.setHeldItemIndex(selectedSlot, false);
        inv.setItem(selectedSlot, pk.item);
        inv.setHeldItemSlotLegacy014(selectedSlot);
        if (UsingItemReceive.shouldClearUsingOnMobEquipment(player.isJavaClient(), player.isUsingItem(), previousHeldIndex, selectedSlot)) {
            player.setUsingItem(false);
        }
    }

    @Override
    public int getPacketId() {
        return ProtocolInfo.toNewProtocolID(ProtocolInfo.MOB_EQUIPMENT_PACKET);
    }

    @Override
    public Class<? extends DataPacket> getPacketClass() {
        return MobEquipmentPacket.class;
    }

    @Override
    public boolean isSupported(GameVersion gameVersion) {
        return ProtocolInfo.isLegacy014(gameVersion.getProtocol()) || gameVersion.getProtocol() >= ProtocolInfo.v1_1_0;
    }
}
