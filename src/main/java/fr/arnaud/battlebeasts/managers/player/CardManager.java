package fr.arnaud.battlebeasts.managers.player;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.config.ConfigLoader;
import fr.arnaud.battlebeasts.models.Stats;
import fr.arnaud.battlebeasts.models.cards.CardTemplate;
import fr.arnaud.battlebeasts.models.cards.CardType;
import fr.arnaud.battlebeasts.utils.ItemBuilder;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CardManager {

    private final BattleBeasts plugin;
    private Map<String, CardTemplate> cardTemplates = new HashMap<>();

    public CardManager(BattleBeasts plugin) {
        this.plugin = plugin;
    }

    public void loadTemplates() {

        ConfigLoader<CardTemplate> cardLoader = new ConfigLoader<>("cards.yml", "cards");

        this.cardTemplates = cardLoader.loadItems(section -> {

            String id = section.getName();
            String displayName = section.getString("display-name", "Unnamed");
            List<String> lore = section.getStringList("lore");
            String texture = section.getString("texture", "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOTY4M2RjN2JjNmRiZGI1ZGM0MzFmYmUyOGRjNGI5YWU2MjViOWU1MzE3YTI5ZjJjNGVjZmU3YmY1YWU1NmMzOCJ9fX0=");

            EntityType entityType = cardLoader.getEnumOrDefault(EntityType.class, section.getString("entity-type"), EntityType.ZOMBIE);
            CardType cardType = cardLoader.getEnumOrDefault(CardType.class, section.getString("type"), CardType.BERSERKER);;

            Stats baseStats = new Stats(
                    section.getInt("base-stats.health", 1),
                    section.getInt("base-stats.strength", 1),
                    section.getInt("base-stats.defense", 1),
                    section.getInt("base-stats.attack-speed", 1),
                    section.getInt("base-stats.crit-chance", 1),
                    section.getInt("base-stats.speed", 1)
            );

            CardTemplate cardTemplate = new CardTemplate(id, entityType, displayName, cardType, lore, texture, baseStats);

            cardTemplate.setItem(createCardItem(cardTemplate));

            return cardTemplate;
        });
    }

    private ItemStack createCardItem(CardTemplate template) {

        if (template == null || template.getTexture() == null) {
            return new ItemStack(Material.PLAYER_HEAD);
        }

        ItemBuilder headItem = new ItemBuilder(Material.PLAYER_HEAD, template.getDisplayName())
                .setTexture(template.getTexture())
                .setLore("", ChatColor.GRAY + "Click on a block to spawn.");

        return headItem.build();
    }

    public CardTemplate getTemplate(String id) {
        return cardTemplates.get(id);
    }
}
