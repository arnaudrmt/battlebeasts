package fr.arnaud.battlebeasts.config;

import fr.arnaud.battlebeasts.BattleBeasts;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.logging.Level;

public class ConfigManager {

    private final BattleBeasts plugin;
    private FileConfiguration config;

    public ConfigManager(BattleBeasts plugin) {
        this.plugin = plugin;
    }

    public void loadConfig() {
        plugin.saveDefaultConfig();

        plugin.reloadConfig();
        this.config = plugin.getConfig();
        plugin.getLogger().log(Level.INFO, "Configuration file has been loaded.");
    }

    public String getDbHost() {
        return config.getString("database.host", "localhost");
    }

    public int getDbPort() {
        return config.getInt("database.port", 5432);
    }

    public String getDbName() {
        return config.getString("database.name", "battlebeasts_db");
    }

    public String getDbUsername() {
        return config.getString("database.username", "postgres");
    }

    public String getDbPassword() {
        return config.getString("database.password", "battlebeasts");
    }
}
