package cn.nukkit.network.process.processor.common;

import cn.nukkit.GameVersion;
import cn.nukkit.Player;
import cn.nukkit.PlayerHandle;
import cn.nukkit.Server;
import cn.nukkit.event.player.PlayerItemConsumeEvent;
import cn.nukkit.inventory.PlayerInventory;
import cn.nukkit.item.Item;
import cn.nukkit.item.ItemGlassBottle;
import cn.nukkit.item.food.Food;
import cn.nukkit.item.food.FoodInBowl;
import cn.nukkit.network.process.DataPacketProcessor;
import cn.nukkit.network.protocol.DataPacket;
import cn.nukkit.network.protocol.EntityEventPacket;
import cn.nukkit.network.protocol.ProtocolInfo;
import cn.nukkit.potion.Potion;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

/**
 * Round 13 (secondary fix): EntityEventPacket handling for the MCPE 0.14
 * family (protocols 45/46/60/70).
 *
 * <p>Registering this processor makes {@code DataPacketManager} claim the
 * packet for 0.14-family sessions, so {@code Player.handleDataPacket}'s
 * ENTITY_EVENT case no longer runs for them. Every event that case handled
 * is reproduced here with identical effect — the craftingType reset, the
 * ENCHANT branch (inert for this family: the 0.14 wire form has no data
 * field, so the decoded data is always 0) and the EATING_ITEM branch
 * (likewise inert: it requires data != 0). Sessions outside the family are
 * untouched: {@link #isSupported} declines them and the stock path applies.
 *
 * <p>The one behaviour this adds is the family's eat-completion event.
 * A 0.14 client reports a finished eat as EntityEventPacket event
 * <b>9</b> — in this generation that byte is both the client's
 * eat-completion signal and the USE_ITEM animation id (the modern
 * EATING_ITEM id 57 and the InventoryTransactionPacket release path the
 * stock settlement hangs off do not exist for these clients, so before
 * this fix the event matched no case and eating never settled). The
 * settlement below is the confluence of MPMPESCore's {@code eatFoodInHand}
 * (Genisys lineage, the production ground truth for this client
 * generation: consume event, USE_ITEM broadcast to self and viewers,
 * nutrition, one item consumed) and MOT's own modern settlement
 * ({@code Food.getByRelative} / {@code eatenBy}, plus the potion branch
 * of the transaction handler).
 */
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EntityEventProcessor extends DataPacketProcessor<EntityEventPacket> {

    public static final EntityEventProcessor INSTANCE = new EntityEventProcessor();

    /** 0.14-family eat-completion event (EntityEventPacket byte 9). */
    private static final int LEGACY014_EAT_ITEM = 9;

    @Override
    public void handle(@NotNull PlayerHandle playerHandle, @NotNull EntityEventPacket pk) {
        Player player = playerHandle.player;

        if (!player.spawned || !player.isAlive()) {
            return;
        }

        if (pk.event != EntityEventPacket.ENCHANT) {
            player.craftingType = Player.CRAFTING_SMALL;
        }

        switch (pk.event) {
            case LEGACY014_EAT_ITEM:
                this.settleLegacy014EatItem(player);
                break;
            case EntityEventPacket.EATING_ITEM:
                // Stock behaviour, kept verbatim: unreachable in effect for
                // this family (legacy decode leaves data == 0), but the
                // branch stays so the packet means the same thing here as
                // it does in Player's case if the wire form ever grows one.
                if (pk.data == 0 || pk.eid != player.getId()) {
                    break;
                }
                pk.isEncoded = false;
                pk.originProtocol = player.protocol;
                player.dataPacket(pk);
                Server.broadcastPacket(player.getViewers().values(), pk);
                break;
            case EntityEventPacket.ENCHANT:
                if (pk.eid != player.getId()) {
                    break;
                }
                // Player's case has a v1_16_0 anvil branch first; it is
                // unreachable for the protocols this processor serves.
                int levels = pk.data; // Sent as negative number of levels lost
                if (levels < 0) {
                    player.setExperience(player.getExperience(), player.getExperienceLevel() + levels);
                }
                break;
            default:
                break;
        }
    }

    /**
     * Settles a 0.14 client's finished eat against the item in hand.
     * Mirrors the modern transaction settlement: a cancelled consume event
     * resyncs the inventory and nothing is consumed; the Food registry
     * applies nutrition/saturation/effects through {@code eatenBy} (which
     * fires its own cancellable PlayerEatFoodEvent); exactly one item is
     * then consumed in survival/adventure.
     */
    private void settleLegacy014EatItem(Player player) {
        PlayerInventory inventory = player.getInventory();
        Item itemInHand = inventory.getItemInHand();
        if (itemInHand == null || itemInHand.isNull()) {
            return;
        }

        if (itemInHand.getId() == Item.POTION) {
            // The potion branch of the modern transaction handler, which
            // MPMPESCore's eat table likewise routes through eatFoodInHand.
            PlayerItemConsumeEvent consumeEvent = new PlayerItemConsumeEvent(player, itemInHand);
            player.getServer().getPluginManager().callEvent(consumeEvent);
            if (consumeEvent.isCancelled()) {
                inventory.sendContents(player);
                return;
            }

            Potion potion = Potion.getPotion(itemInHand.getDamage());
            this.broadcastUseItem(player);
            if (player.isSurvival() || player.isAdventure()) {
                inventory.decreaseCount(inventory.getHeldItemSlot());
                inventory.addItem(new ItemGlassBottle());
            }
            if (potion != null) {
                potion.applyPotion(player);
            }
            return;
        }

        Food food = Food.getByRelative(itemInHand);
        if (food == null) {
            return;
        }

        PlayerItemConsumeEvent consumeEvent = new PlayerItemConsumeEvent(player, itemInHand);
        player.getServer().getPluginManager().callEvent(consumeEvent);
        if (consumeEvent.isCancelled()) {
            inventory.sendContents(player);
            return;
        }

        if (!food.eatenBy(player)) {
            return;
        }

        this.broadcastUseItem(player);

        // FoodInBowl has already replaced the held slot with the empty
        // bowl inside eatenBy; decrementing here would eat the bowl.
        // (MPMPESCore returns the bowl by adding it after the decrement —
        // same end state, reached the other way round.)
        if (!(food instanceof FoodInBowl) && (player.isSurvival() || player.isAdventure())) {
            inventory.decreaseCount(inventory.getHeldItemSlot());
        }
    }

    /** The USE_ITEM animation, to the eater and to everyone who can see them (MPMPESCore parity). */
    private void broadcastUseItem(Player player) {
        EntityEventPacket self = new EntityEventPacket();
        self.eid = player.getId();
        self.event = EntityEventPacket.USE_ITEM;
        player.dataPacket(self);

        EntityEventPacket viewers = new EntityEventPacket();
        viewers.eid = player.getId();
        viewers.event = EntityEventPacket.USE_ITEM;
        Server.broadcastPacket(player.getViewers().values(), viewers);
    }

    @Override
    public int getPacketId() {
        return ProtocolInfo.toNewProtocolID(ProtocolInfo.ENTITY_EVENT_PACKET);
    }

    @Override
    public Class<? extends DataPacket> getPacketClass() {
        return EntityEventPacket.class;
    }

    @Override
    public boolean isSupported(GameVersion gameVersion) {
        int protocol = gameVersion.getProtocol();
        return protocol >= ProtocolInfo.v0_14_0 && protocol <= ProtocolInfo.v0_14_3;
    }
}
