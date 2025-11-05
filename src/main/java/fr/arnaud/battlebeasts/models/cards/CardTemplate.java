package fr.arnaud.battlebeasts.models.cards;

import fr.arnaud.battlebeasts.models.Stats;
import org.bukkit.ChatColor;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.stream.Collectors;

public class CardTemplate {

    private final String id;
    private final EntityType entityType;
    private final String displayName;
    private final CardType type;
    private final List<String> lore;
    private final String texture;
    private final Stats baseStats;

    private ItemStack item;

    public CardTemplate(String id, EntityType entityType, String displayName, CardType type,
                        List<String> lore, String texture, Stats baseStats) {
        this.id = id;
        this.entityType = entityType;
        this.displayName = displayName;
        this.type = type;
        this.lore = lore;
        this.texture = texture;
        this.baseStats = baseStats;
    }

    public String getId() { return id; }
    public EntityType getEntityType() { return entityType; }
    public String getDisplayName() { return ChatColor.translateAlternateColorCodes('&', displayName); }
    public CardType getType() { return type; }
    public Stats getBaseStats() { return baseStats; }
    public String getTexture() { return texture; }
    public ItemStack getItem() { return item.clone(); }

    public List<String> getLore() {
        return lore.stream()
                .map(l -> ChatColor.translateAlternateColorCodes('&', l))
                .collect(Collectors.toList());
    }

    public void setItem(ItemStack item) { this.item = item; }
}
