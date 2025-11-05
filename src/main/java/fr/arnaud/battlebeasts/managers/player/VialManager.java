package fr.arnaud.battlebeasts.managers.player;

import de.tr7zw.nbtapi.NBTItem;
import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.config.ConfigLoader;
import fr.arnaud.battlebeasts.models.vials.StatType;
import fr.arnaud.battlebeasts.models.vials.VialTemplate;
import fr.arnaud.battlebeasts.utils.ItemBuilder;
import fr.arnaud.battlebeasts.utils.TextUtils;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public class VialManager {
    private final BattleBeasts plugin;

    private Map<String, VialTemplate> vialTemplates = new HashMap<>();

    public VialManager(BattleBeasts plugin) {
        this.plugin = plugin;
    }

    public void loadTemplates() {

        ConfigLoader<VialTemplate> vialLoader = new ConfigLoader<>("vials.yml", "vials");

        this.vialTemplates = vialLoader.loadItems(section -> {

            String id = section.getName();
            String displayName = section.getString("display-name", "Unnamed");
            String texture = section.getString("texture", "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOTY4M2RjN2JjNmRiZGI1ZGM0MzFmYmUyOGRjNGI5YWU2MjViOWU1MzE3YTI5ZjJjNGVjZmU3YmY1YWU1NmMzOCJ9fX0=");
            List<String> lore = section.getStringList("lore");

            StatType statType = vialLoader.getEnumOrDefault(StatType.class, section.getString("stat"), StatType.EXPERIENCE);

            int value = section.getInt("value");

            VialTemplate vialTemplate = new VialTemplate(id, displayName, lore, texture, statType, value);

            ItemStack item = createVialItem(vialTemplate);
            vialTemplate.setItem(item);

            return vialTemplate;
        });
    }

    private ItemStack createVialItem(VialTemplate template) {

        if (template.getTexture() == null || template.getDisplayName() == null) return new ItemStack(Material.PLAYER_HEAD);

        ItemStack headItem = new ItemBuilder(Material.PLAYER_HEAD, template.getDisplayName())
                .setTexture(template.getTexture())
                .setLore("",
                        ChatColor.GRAY + "Grants +" + template.getValue() + " " +
                                TextUtils.capitalizeFirstLetter(template.getStatType().name()).replace("_", " "))
                .build();

        NBTItem nbtItem = new NBTItem(headItem);
        nbtItem.setString("battlebeasts_item_type", "vial");
        nbtItem.setString("vial_id", template.getId());

        return nbtItem.getItem();
    }

    public VialTemplate getTemplateFromItem(ItemStack item) {

        if (item == null || item.getType() == Material.AIR) return  null;

        NBTItem nbtItem = new NBTItem(item);
        return nbtItem.hasKey("vial_id") ? getTemplate(nbtItem.getString("vial_id")) : null;
    }

    public VialTemplate getRandomVial() {
        if (vialTemplates.isEmpty()) return null;

        List<VialTemplate> weapons = new ArrayList<>(vialTemplates.values());
        return weapons.get(new Random().nextInt(weapons.size()));
    }

    public VialTemplate getTemplate(String id) {
        return vialTemplates.get(id);
    }

    public List<VialTemplate> getVialTemplates() {
        return new ArrayList<>(vialTemplates.values());
    }
}
