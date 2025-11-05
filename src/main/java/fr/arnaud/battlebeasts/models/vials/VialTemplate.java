package fr.arnaud.battlebeasts.models.vials;

import org.bukkit.ChatColor;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.stream.Collectors;

public class VialTemplate {
    private final String id;
    private final String displayName;
    private final List<String> lore;
    private final String texture;
    private final StatType statType;
    private final int value;

    private ItemStack item;

    public VialTemplate(String id, String displayName, List<String> lore, String texture, StatType statType, int value) {
        this.id = id;
        this.displayName = displayName;
        this.lore = lore;
        this.texture = texture;
        this.statType = statType;
        this.value = value;
    }

    public String getId() { return id; }
    public String getDisplayName() { return ChatColor.translateAlternateColorCodes('&', displayName); }
    public String getTexture() { return texture; }
    public StatType getStatType() { return statType; }
    public int getValue() { return value; }
    public ItemStack getItem() { return item.clone(); }

    public List<String> getLore() {
        return lore.stream()
            .map(l -> ChatColor.translateAlternateColorCodes('&', l))
            .collect(Collectors.toList());
    }

    public void setItem(ItemStack item) { this.item = item; }
}
