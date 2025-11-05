package fr.arnaud.battlebeasts.guis;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.database.dao.CardDAO;
import fr.arnaud.battlebeasts.models.PlayerProfile;
import fr.arnaud.battlebeasts.models.VaultItem;
import fr.arnaud.battlebeasts.models.cards.Card;
import fr.arnaud.battlebeasts.models.vials.StatType;
import fr.arnaud.battlebeasts.models.vials.VialTemplate;
import fr.arnaud.battlebeasts.utils.InventoryBuilder;
import fr.arnaud.battlebeasts.utils.ItemBuilder;
import fr.arnaud.battlebeasts.utils.TextUtils;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class VialSelectionGUI extends InventoryBuilder {

    private final BattleBeasts plugin;
    private final Card card;

    public VialSelectionGUI(Player player, Card card) {
        super(player, "Apply a Vial", player, 9 * 3, false);
        this.plugin = BattleBeasts.getInstance();
        this.card = card;
    }

    @Override
    public void createItems(Player player, Inventory inventory) {
        PlayerProfile profile = plugin.getPlayerProfileManager().getProfile(player.getUniqueId());
        if (profile == null) return;

        Map<String, Integer> playerVials = profile.getVaultContents().stream()
                .filter(item -> "VIAL".equalsIgnoreCase(item.getItemType()))
                .sorted(Comparator.comparingInt((VaultItem v) -> getVialRank(v.getItemTemplateId())))
                .collect(Collectors.toMap(
                        VaultItem::getItemTemplateId,
                        VaultItem::getQuantity,
                        (a, b) -> a,
                        LinkedHashMap::new));

        int currentSlot = 0;
        for (Map.Entry<String, Integer> vial : playerVials.entrySet()) {
            VialTemplate vialTemplate = plugin.getVialManager().getTemplate(vial.getKey());
            int quantity = vial.getValue();

            if (vialTemplate == null || quantity < 1) continue;

            ItemBuilder itemBuilder = new ItemBuilder(Material.PLAYER_HEAD, vialTemplate.getDisplayName())
                    .setTexture(vialTemplate.getTexture())
                    .setLore(
                            "",
                            ChatColor.GRAY + "Stat: " + ChatColor.YELLOW +
                                    TextUtils.capitalizeFirstLetter(vialTemplate.getStatType().name()).replace("_", " "),
                            ChatColor.GRAY + "Bonus: " + ChatColor.GREEN + "+" + vialTemplate.getValue(),
                            ""
                    );

            vialTemplate.getLore().forEach(itemBuilder::addLore);
            itemBuilder.addLore("");
            itemBuilder.addLore(ChatColor.GRAY + "You own: " + ChatColor.AQUA + quantity);
            itemBuilder.addLore("");

            itemBuilder.addLore(ChatColor.YELLOW + "» Click to apply one");
            itemBuilder.addLore(ChatColor.YELLOW + "» Shift-Click to apply all");

            addItem(currentSlot, itemBuilder.build(), event -> {
                handleVialClick(event, vialTemplate, profile, quantity);
                plugin.getLabManager().respawnPedestalMobs(player);
            });
            currentSlot++;
        }
    }

    private void handleVialClick(InventoryClickEvent event, VialTemplate vialTemplate, PlayerProfile profile, int quantity) {
        Player player = (Player) event.getWhoClicked();
        if (quantity <= 0) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }

        int amountToApply = 1;
        if (event.getClick() == ClickType.SHIFT_LEFT || event.getClick() == ClickType.SHIFT_RIGHT) {
            amountToApply = quantity;
        }

        applyVials(player, profile, vialTemplate, amountToApply);

        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.2f);
        refreshGUI(player);
    }

    private void applyVials(Player player, PlayerProfile profile, VialTemplate vial, int amount) {
        for (int i = 0; i < amount; i++) {
            if (vial.getStatType() == StatType.EXPERIENCE) {
                plugin.getLevelingManager().addExperience(card, vial.getValue(), player);
            } else {
                card.getBonusStats().addStat(vial.getStatType(), vial.getValue());
            }
        }

        new CardDAO().updateCardStatsAsync(card, success -> {});
        plugin.getPlayerProfileManager().updateVault(profile, vial.getId(), "VIAL", -amount);

        Optional<VaultItem> vaultItemOpt = profile.getVaultContents().stream()
                .filter(item -> item.getItemTemplateId().equals(vial.getId())).findFirst();

        if (vaultItemOpt.isPresent()) {
            VaultItem vaultItem = vaultItemOpt.get();
            vaultItem.setQuantity(vaultItem.getQuantity() - amount);
            if (vaultItem.getQuantity() <= 0) {
                profile.getVaultContents().remove(vaultItem);
            }
        }
    }

    private static int getVialRank(String id) {
        if (id.contains("perfect")) return 1;
        if (id.contains("major")) return 2;
        if (id.contains("minor")) return 3;
        return 4;
    }

    private void refreshGUI(Player player) {
        createItems(player, getInventory(player));
    }
}