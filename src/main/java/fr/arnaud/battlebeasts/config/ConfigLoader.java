package fr.arnaud.battlebeasts.config;

import fr.arnaud.battlebeasts.BattleBeasts;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.logging.Level;

public class ConfigLoader<T> {

    private final BattleBeasts plugin;

    private final String fileName;
    private final String sectionName;

    public ConfigLoader(String fileName, String sectionName) {
        this.plugin = BattleBeasts.getInstance();
        this.fileName = fileName;
        this.sectionName = sectionName;
    }

    public Map<String, T> loadItems(Function<ConfigurationSection, T> dataMapper) {

        Map<String, T> loadedItems = new HashMap<>();

        File configFile = new File(plugin.getDataFolder(), fileName);
        if (!configFile.exists()) {
            plugin.saveResource(fileName, false);
        }

        FileConfiguration config = YamlConfiguration.loadConfiguration(configFile);
        ConfigurationSection mainSection = config.getConfigurationSection(sectionName);

        if (mainSection == null) {
            plugin.getLogger().log(Level.WARNING, "No '" + sectionName + "' section found in " + fileName + "!");
            return loadedItems;
        }

        for (String id : mainSection.getKeys(false)) {
            if (id == null || id.isEmpty()) continue;
            ConfigurationSection itemSection = mainSection.getConfigurationSection(id);
            if (itemSection == null) {
                plugin.getLogger().log(Level.WARNING, "Missing section for id '" + id + "' in " + fileName);
                continue;
            }
            try {
                if (loadedItems.containsKey(id)) {
                    plugin.getLogger().log(Level.WARNING, "Duplicate id '" + id + "' in " + fileName);
                }
                T item = dataMapper.apply(itemSection);
                loadedItems.put(id, item);
            } catch (Exception e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to load item id '" + id + "' from " + fileName, e);
            }
        }

        plugin.getLogger().log(Level.INFO, "Successfully loaded " + loadedItems.size() + " item(s) from " + fileName);
        return loadedItems;
    }

    public <E extends Enum<E>> E getEnumOrDefault(Class<E> enumClass, String value, E defaultValue) {
        if (value == null) return defaultValue;
        try {
            return Enum.valueOf(enumClass, value.toUpperCase());
        } catch(IllegalArgumentException e) {
            return defaultValue;
        }
    }
}
