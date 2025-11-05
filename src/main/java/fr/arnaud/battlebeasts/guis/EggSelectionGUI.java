package fr.arnaud.battlebeasts.guis;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.database.dao.PlayerProfileDAO;
import fr.arnaud.battlebeasts.models.HatchingProgress;
import fr.arnaud.battlebeasts.models.PlayerProfile;
import fr.arnaud.battlebeasts.models.VaultItem;
import fr.arnaud.battlebeasts.models.items.HatcherEggTemplate;
import fr.arnaud.battlebeasts.utils.InventoryBuilder;
import fr.arnaud.battlebeasts.utils.ItemBuilder;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.sql.Timestamp;
import java.util.List;
import java.util.stream.Collectors;

public class EggSelectionGUI extends InventoryBuilder {

    private final BattleBeasts plugin;    
    
    public EggSelectionGUI(Player player) {
        super(player, "Select an Egg to Hatch", player, 9 * 2, false);
        this.plugin = BattleBeasts.getInstance();
    }

    @Override
    public void createItems(Player player, Inventory inventory) {
        PlayerProfile profile = plugin.getPlayerProfileManager().getProfile(player.getUniqueId());
        if (profile == null) return;

        List<VaultItem> playerEggs = profile.getVaultContents().stream()
                .filter(item -> "EGG".equalsIgnoreCase(item.getItemType()))
                .collect(Collectors.toList());

        for (VaultItem eggVaultItem : playerEggs) {
            HatcherEggTemplate eggTemplate = plugin.getHatcherEggManager().getTemplate(eggVaultItem.getItemTemplateId());
            if (eggTemplate == null) continue;

            ItemBuilder eggItem = new ItemBuilder(Material.PLAYER_HEAD, eggTemplate.getDisplayName())
                    .setTexture(eggTemplate.getTexture())
                    .setLore("",
                            ChatColor.YELLOW + "» Click to start hatching!");

            eggItem.setAmount(eggVaultItem.getQuantity());

            addItem(playerEggs.indexOf(eggVaultItem), eggItem.build(), event -> {
                handleEggSelection(player, profile, eggTemplate);
            });
        }
    }

    private void handleEggSelection(Player player, PlayerProfile profile, HatcherEggTemplate egg) {
        long finishTimeMillis = System.currentTimeMillis() + (egg.getHatchTimeSeconds() * 1000L);
        Timestamp finishTime = new Timestamp(finishTimeMillis);

        profile.setHatchingProgress(new HatchingProgress(egg.getId(), finishTime));

        new PlayerProfileDAO().saveHatchingProgressAsync(profile.getProfileId(), egg.getId(), finishTime);
        plugin.getPlayerProfileManager().updateVault(profile, egg.getId(), "EGG", -1);

        player.sendMessage(ChatColor.GREEN + "Your " + egg.getDisplayName() + ChatColor.GREEN + " is now hatching!");
        player.playSound(player.getLocation(), Sound.BLOCK_CHEST_OPEN, 1f, 1.2f);

        player.closeInventory();
        new HatcherGUI(player).open();
    }
}