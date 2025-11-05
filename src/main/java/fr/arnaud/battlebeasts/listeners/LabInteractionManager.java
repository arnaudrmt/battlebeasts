package fr.arnaud.battlebeasts.listeners;

import de.tr7zw.nbtapi.NBTItem;
import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.guis.MobCardGUI;
import fr.arnaud.battlebeasts.models.PlayerProfile;
import fr.arnaud.battlebeasts.models.cards.Card;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public class LabInteractionManager implements Listener {

    private final BattleBeasts plugin = BattleBeasts.getInstance();

    @EventHandler
    public void onPedestalInteract(PlayerInteractAtEntityEvent event) {

        Player player = event.getPlayer();
        Entity clicked = event.getRightClicked();

        if (event.getHand() != EquipmentSlot.HAND) return;
        if (!player.getWorld().getName().toLowerCase().contains("lab")) return;

        if (!clicked.hasMetadata("pedestal_card_id")) return;

        event.setCancelled(true);

        int cardDbId;
        try {
            cardDbId = clicked.getMetadata("pedestal_card_id").get(0).asInt();
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to read pedestal_card_id metadata for " + player.getName());
            return;
        }

        PlayerProfile profile = plugin.getPlayerProfileManager().getProfile(player.getUniqueId());
        if (profile == null) return;

        Card card = profile.getOwnedCards().stream()
                .filter(c -> c.getDatabaseId() == cardDbId)
                .findFirst()
                .orElse(null);

        if (card == null) return;

        new MobCardGUI(player, card).open();
    }

    @EventHandler
    public void onEntityDamage(EntityDamageEvent event) {

        if (!event.getEntity().hasMetadata("pedestal_mob")) return;
        event.setCancelled(true);
    }

    @EventHandler
    public void onQueueItemClick(PlayerInteractEvent event) {

        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if (item == null || !event.getAction().name().contains("RIGHT")) return;
        if (!player.getWorld().getName().toLowerCase().contains("lab")) return;

        event.setCancelled(true);

        NBTItem nbtItem = new NBTItem(item);

        if (!nbtItem.hasKey("battlebeasts_item")) return;

        if (nbtItem.getString("item_type").equals("join_matchmaking")) {
            plugin.getArenaManager().addPlayerToQueue(player);
            player.getInventory().setItem(8, plugin.getItemManager().getLeaveQueueItem());
        } else if (nbtItem.getString("item_type").equals("leave_matchmaking")) {
            plugin.getArenaManager().removePlayerFromQueue(player);
            player.getInventory().setItem(8, plugin.getItemManager().getJoinQueueItem());
        }
    }
}
