package fr.arnaud.battlebeasts.models.items;

import org.bukkit.ChatColor;
import org.bukkit.inventory.ItemStack;

public class HatcherEggTemplate {
    private final String id;
    private final String displayName;
    private final String texture;
    private final String mobIdToHatch;
    private final long hatchTimeSeconds;
    private ItemStack item;

    public HatcherEggTemplate(String id, String displayName, String texture, String mobIdToHatch, long hatchTimeSeconds) {
        this.id = id;
        this.displayName = displayName;
        this.texture = texture;
        this.mobIdToHatch = mobIdToHatch;
        this.hatchTimeSeconds = hatchTimeSeconds;
    }

    public String getId() { return id; }
    public String getDisplayName() { return ChatColor.translateAlternateColorCodes('&', displayName); }
    public String getTexture() { return texture; }
    public String getMobIdToHatch() { return mobIdToHatch; }
    public long getHatchTimeSeconds() { return hatchTimeSeconds; }
    public ItemStack getItem() { return item.clone(); }

    public void setItem(ItemStack item) { this.item = item; }
}
