package fr.arnaud.battlebeasts.guis;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.models.Stats;
import fr.arnaud.battlebeasts.models.cards.Card;
import fr.arnaud.battlebeasts.models.cards.CardTemplate;
import fr.arnaud.battlebeasts.models.items.WeaponTemplate;
import fr.arnaud.battlebeasts.utils.CombatUtils;
import fr.arnaud.battlebeasts.utils.InventoryBuilder;
import fr.arnaud.battlebeasts.utils.ItemBuilder;
import fr.arnaud.battlebeasts.utils.TextUtils;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class MobCardGUI extends InventoryBuilder {

    private final BattleBeasts plugin;
    private final Card card;

    public MobCardGUI(Player player, Card card) {
        super(player, "Card Details", player, 9 * 4, false);
        this.plugin = BattleBeasts.getInstance();
        this.card = card;
    }

    @Override
    public void createItems(Player player, Inventory inventory) {
        CardTemplate template = card.getTemplate();
        int level = plugin.getLevelingManager().getLevelFromExperience(card.getExperience());

        Stats finalStats = CombatUtils.calculateLiveStats(card);

        List<String> cardLore = new ArrayList<>();
        cardLore.add("");
        cardLore.add(ChatColor.GRAY + "Level: " + ChatColor.AQUA + level);
        cardLore.add(ChatColor.GRAY + "XP: " + ChatColor.BLUE + card.getExperience() + ChatColor.GRAY + "/" +
                ChatColor.BLUE + plugin.getLevelingManager().getExperienceForLevel(level + 1));
        cardLore.add(ChatColor.GRAY + "Type: " + ChatColor.YELLOW + TextUtils.capitalizeFirstLetter(template.getType().name()));
        cardLore.add("");
        template.getLore().forEach(line -> cardLore.add(ChatColor.translateAlternateColorCodes('&', line)));

        ItemStack cardItem = new ItemBuilder(Material.PLAYER_HEAD, template.getDisplayName())
                .setTexture(template.getTexture())
                .setLore(cardLore)
                .build();

        ItemStack healthItem = createStatItem(Material.APPLE, ChatColor.RED + "❤ Health", finalStats.getHealth());
        ItemStack strengthItem = createStatItem(Material.IRON_SWORD, ChatColor.RED + "⚔ Strength", finalStats.getStrength());
        ItemStack defenseItem = createStatItem(Material.IRON_CHESTPLATE, ChatColor.BLUE + "❈ Defense", finalStats.getDefense());
        ItemStack attackSpeedItem = createStatItem(Material.SUGAR, ChatColor.YELLOW + "✦ Attack Speed", finalStats.getAttackSpeed());
        ItemStack critChanceItem = createStatItem(Material.BOW, ChatColor.GOLD + "☣ Crit Chance", finalStats.getCritChance());
        ItemStack speedItem = createStatItem(Material.LEATHER_BOOTS, ChatColor.WHITE + "⚘ Speed", finalStats.getSpeed());

        ItemStack applyVialItem = new ItemBuilder(Material.EXPERIENCE_BOTTLE, ChatColor.GREEN + "Apply a Vial")
                .setLore(
                        "",
                        ChatColor.GRAY + "Click to open your Vial Vault",
                        ChatColor.GRAY + "and enhance this card's stats."
                )
                .addFlag(ItemFlag.HIDE_ATTRIBUTES)
                .build();

        ItemBuilder weaponItemBuilder = new ItemBuilder(Material.ANVIL, ChatColor.AQUA + "Equip a Weapon");
        if (card.getEquippedWeaponId() != null) {
            WeaponTemplate equippedWeapon = plugin.getWeaponManager().getTemplate(card.getEquippedWeaponId());
            if (equippedWeapon != null) {
                weaponItemBuilder.setDisplayName(ChatColor.AQUA + "Equipped: " + ChatColor.YELLOW + equippedWeapon.getDisplayName());
                weaponItemBuilder.setLore("", ChatColor.GRAY + "Click to change your weapon.");
            }
        } else {
            weaponItemBuilder.setLore("", ChatColor.GRAY + "This card has no weapon equipped.",
                    ChatColor.GRAY + "Click to open your Armory.");
        }
        ItemStack applyWeaponItem = weaponItemBuilder.build();

        ItemStack grayPane = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE, " ").build();

        for (int i = 0; i < 9; i++) {
            addItem(i, grayPane);
            addItem(i + 27, grayPane);
        }

        addItem(4, cardItem);

        addItem(11, healthItem);
        addItem(13, strengthItem);
        addItem(15, defenseItem);

        addItem(20, attackSpeedItem);
        addItem(22, critChanceItem);
        addItem(24, speedItem);

        addItem(34, applyWeaponItem, event -> {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
            new WeaponSelectionGUI(player, card).open();
        });

        addItem(35, applyVialItem, event -> {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
            new VialSelectionGUI(player, card).open();
        });
    }

    private ItemStack createStatItem(Material material, String name, int value) {
        return new ItemBuilder(material, name + ": " + ChatColor.GREEN + value)
                .setLore(
                        "",
                        ChatColor.GRAY + "This is the total " + ChatColor.stripColor(name).toLowerCase(),
                        ChatColor.GRAY + "of your card, including all",
                        ChatColor.GRAY + "bonuses from levels and vials."
                )
                .addFlag(ItemFlag.HIDE_ATTRIBUTES)
                .build();
    }
}