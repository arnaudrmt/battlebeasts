package fr.arnaud.battlebeasts.guis;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.database.dao.CardDAO;
import fr.arnaud.battlebeasts.models.PlayerProfile;
import fr.arnaud.battlebeasts.models.VaultItem;
import fr.arnaud.battlebeasts.models.cards.Card;
import fr.arnaud.battlebeasts.models.items.WeaponTemplate;
import fr.arnaud.battlebeasts.utils.InventoryBuilder;
import fr.arnaud.battlebeasts.utils.ItemBuilder;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;

import java.util.List;
import java.util.stream.Collectors;

public class WeaponSelectionGUI extends InventoryBuilder {

    private final BattleBeasts plugin;
    private final Card card;

    public WeaponSelectionGUI(Player player, Card card) {
        super(player, "Equip a Weapon", player, 9 * 4, false);
        this.plugin = BattleBeasts.getInstance();
        this.card = card;
    }

    @Override
    public void createItems(Player player, Inventory inventory) {
        PlayerProfile profile = plugin.getPlayerProfileManager().getProfile(player.getUniqueId());
        if (profile == null) return;

        List<VaultItem> playerWeapons = profile.getVaultContents().stream()
                .filter(item -> "WEAPON".equalsIgnoreCase(item.getItemType()))
                .collect(Collectors.toList());

        int currentSlot = 0;
        for (VaultItem weaponVaultItem : playerWeapons) {
            WeaponTemplate weaponTemplate = plugin.getWeaponManager().getTemplate(weaponVaultItem.getItemTemplateId());
            if (weaponTemplate == null) continue;

            boolean isCompatible = card.getTemplate().getType() == weaponTemplate.getRequiredType();

            ItemBuilder weaponItemBuilder = new ItemBuilder(weaponTemplate.getMaterial(), weaponTemplate.getDisplayName())
                    .setLore(weaponTemplate.getLore())
                    .addLore("")
                    .addFlag(ItemFlag.HIDE_ATTRIBUTES);

            if (isCompatible) {
                weaponItemBuilder.setAmount(weaponVaultItem.getQuantity());
                weaponItemBuilder.addLore(ChatColor.GREEN + "✔ Compatible");
                weaponItemBuilder.addLore(ChatColor.YELLOW + "» Click to equip");

                addItem(currentSlot, weaponItemBuilder.build(), event -> {
                    handleWeaponClick(event, weaponTemplate, profile);
                    plugin.getLabManager().respawnPedestalMobs(player);
                });
            } else {
                weaponItemBuilder.setAmount(1);
                weaponItemBuilder.setDisplayName(ChatColor.RED + ChatColor.stripColor(weaponTemplate.getDisplayName()));
                weaponItemBuilder.addLore(ChatColor.RED + "✖ Incompatible");
                weaponItemBuilder.addLore("");
                weaponItemBuilder.addLore(ChatColor.RED + "Required Type: " + weaponTemplate.getRequiredType());
                weaponItemBuilder.addLore(ChatColor.RED + "Card Type: " + card.getTemplate().getType());
                weaponItemBuilder.addFlag(ItemFlag.HIDE_ATTRIBUTES);

                addItem(currentSlot, weaponItemBuilder.build());
            }

            currentSlot++;
        }
    }

    private void handleWeaponClick(InventoryClickEvent event, WeaponTemplate weaponTemplate, PlayerProfile profile) {
        Player player = (Player) event.getWhoClicked();

        card.setEquippedWeaponId(weaponTemplate.getId());

        new CardDAO().updateCardWeaponAsync(card.getDatabaseId(), weaponTemplate.getId(), success -> {});
        plugin.getPlayerProfileManager().updateVault(profile, weaponTemplate.getId(), "WEAPON", -1);

        player.sendMessage(ChatColor.GREEN + "Arme équipée avec succès !");
        player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_IRON, 1f, 1f);

        player.closeInventory();
        new MobCardGUI(player, card).open();
    }
}