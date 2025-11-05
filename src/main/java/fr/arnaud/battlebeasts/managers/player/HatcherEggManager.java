package fr.arnaud.battlebeasts.managers.player;

import de.tr7zw.nbtapi.NBTItem;
import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.config.ConfigLoader;
import fr.arnaud.battlebeasts.models.items.HatcherEggTemplate;
import fr.arnaud.battlebeasts.utils.ItemBuilder;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

public class HatcherEggManager {

    private final BattleBeasts plugin;
    private Map<String, HatcherEggTemplate> eggTemplates = new HashMap<>();

    public HatcherEggManager(BattleBeasts plugin) {
        this.plugin = plugin;
    }

    public void loadTemplates() {

        ConfigLoader<HatcherEggTemplate> eggLoader = new ConfigLoader<>("eggs.yml", "eggs");

        this.eggTemplates = eggLoader.loadItems(section -> {

            String id = section.getName();
            String displayName = section.getString("display-name", "Unnamed");
            String texture = section.getString("texture", "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOTY4M2RjN2JjNmRiZGI1ZGM0MzFmYmUyOGRjNGI5YWU2MjViOWU1MzE3YTI5ZjJjNGVjZmU3YmY1YWU1NmMzOCJ9fX0=");
            String mobId = section.getString("mob-id");
            int hatchTime = section.getInt("hatch-time-seconds", 0);

            if (mobId == null || texture == null) {
                plugin.getLogger().log(Level.WARNING, "Skipping egg '" + section + "' due to missing mob-id or texture.");
                mobId = "zombie";
                texture = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOTY4M2RjN2JjNmRiZGI1ZGM0MzFmYmUyOGRjNGI5YWU2MjViOWU1MzE3YTI5ZjJjNGVjZmU3YmY1YWU1NmMzOCJ9fX0=";
            }

            HatcherEggTemplate template = new HatcherEggTemplate(id, displayName, texture, mobId, hatchTime);

            template.setItem(createEggItem(template));

            eggTemplates.put(id, template);

            return template;
        });
    }

    public HatcherEggTemplate getTemplateFromItem(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return null;

        NBTItem nbtItem = new NBTItem(item);
        return nbtItem.hasKey("egg_id") ? getTemplate(nbtItem.getString("egg_id")) : null;
    }

    private ItemStack createEggItem(HatcherEggTemplate template) {

        if (template == null || template.getTexture() == null) {
            return new ItemStack(Material.PLAYER_HEAD);
        }

        ItemBuilder headItem = new ItemBuilder(Material.PLAYER_HEAD, template.getDisplayName())
                .setTexture(template.getTexture())
                        .setLore("", 
                                ChatColor.GRAY + "Hatches into a " + template.getMobIdToHatch().toLowerCase(),
                                ChatColor.GRAY + "Hatch Time: " + (template.getHatchTimeSeconds() / 60) + " minutes.");

        NBTItem nbti = new NBTItem(headItem.build());
        nbti.setString("battlebeasts_item_type", "EGG");
        nbti.setString("egg_id", template.getId());

        return nbti.getItem();
    }

    public HatcherEggTemplate getTemplate(String id) {
        return eggTemplates.get(id);
    }

    public List<HatcherEggTemplate> getEggTemplates() {
        return new ArrayList<>(eggTemplates.values());
    }
}
