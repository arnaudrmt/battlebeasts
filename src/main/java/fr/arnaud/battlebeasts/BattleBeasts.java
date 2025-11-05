package fr.arnaud.battlebeasts;

import fr.arnaud.battlebeasts.commands.*;
import fr.arnaud.battlebeasts.config.ConfigManager;
import fr.arnaud.battlebeasts.database.DatabaseManager;
import fr.arnaud.battlebeasts.database.dao.TableSetupDAO;
import fr.arnaud.battlebeasts.game.arena.AbstractArena;
import fr.arnaud.battlebeasts.game.arena.ArenaListener;
import fr.arnaud.battlebeasts.game.arena.ArenaManager;
import fr.arnaud.battlebeasts.game.boss.BossManager;
import fr.arnaud.battlebeasts.listeners.LabInteractionManager;
import fr.arnaud.battlebeasts.listeners.PlayerConnectionListener;
import fr.arnaud.battlebeasts.managers.PlayerScoreboardManager;
import fr.arnaud.battlebeasts.managers.lab.LabManager;
import fr.arnaud.battlebeasts.managers.player.*;
import fr.arnaud.battlebeasts.managers.util.ItemManager;
import fr.arnaud.battlebeasts.utils.BossBarManager;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;
import java.util.logging.Level;

public class BattleBeasts extends JavaPlugin {

    private static BattleBeasts instance;

    private ConfigManager configManager;
    private DatabaseManager databaseManager;

    private PlayerProfileManager playerProfileManager;
    private LevelingManager levelingManager;
    private CardManager cardManager;

    private WeaponManager weaponManager;
    private VialManager vialManager;
    private HatcherEggManager hatcherEggManager;

    private MobManager mobManager;

    private LabManager labManager;

    private ArenaManager arenaManager;
    private BossManager bossManager;

    private PlayerScoreboardManager playerScoreboardManager;
    private BossBarManager bossBarManager;
    private ItemManager itemManager;

    @Override
    public void onEnable() {

        instance = this;

        getLogger().log(Level.INFO, "Initializing managers...");

        configManager = new ConfigManager(this);
        configManager.loadConfig();

        databaseManager = new DatabaseManager(this);
        databaseManager.connect();

        playerProfileManager = new PlayerProfileManager(this);
        levelingManager = new LevelingManager();

        cardManager = new CardManager(this);
        cardManager.loadTemplates();

        weaponManager = new WeaponManager(this);
        weaponManager.loadTemplates();

        vialManager = new VialManager(this);
        vialManager.loadTemplates();

        hatcherEggManager = new HatcherEggManager(this);
        hatcherEggManager.loadTemplates();

        mobManager = new MobManager(this);

        labManager = new LabManager(this);

        arenaManager = new ArenaManager(this);
        bossManager = new BossManager(this);

        playerScoreboardManager = new PlayerScoreboardManager();
        bossBarManager = new BossBarManager();
        itemManager = new ItemManager();

        getLogger().log(Level.INFO, "Verifying database schema...");
        new TableSetupDAO().createTables();

        getLogger().log(Level.INFO, "Registering listeners...");
        getServer().getPluginManager().registerEvents(new PlayerConnectionListener(), this);
        getServer().getPluginManager().registerEvents(new LabInteractionManager(), this);
        getServer().getPluginManager().registerEvents(new ArenaListener(), this);

        getLogger().log(Level.INFO, "Registering commands...");
        getCommand("vault").setExecutor(new VaultCommand());
        getCommand("boss").setExecutor(new BossCommand());
        getCommand("hatcher").setExecutor(new HatcherCommand());
        getCommand("cards").setExecutor(new CardsCommand());
        getCommand("items").setExecutor(new ItemsCommand());

        getLogger().log(Level.INFO, "BattleBeasts has been enabled successfully!");
    }

    @Override
    public void onDisable() {

        Bukkit.getOnlinePlayers().forEach(player -> {
            player.kickPlayer("The server is restarting. Please wait a bit before logging back in.");
        });

        if (databaseManager != null) {
            databaseManager.disconnect();
        }

        labManager.despawnAllPedestalMobs();
        arenaManager.getActiveArenas().values().stream().filter(Objects::nonNull)
                .forEach(AbstractArena::cleanUp);

        getLogger().log(Level.INFO, "BattleBeasts has been disabled.");
    }

    public ConfigManager getConfigManager() { return configManager; }

    public DatabaseManager getDatabaseManager() { return databaseManager; }

    public PlayerProfileManager getPlayerProfileManager() { return playerProfileManager; }

    public LevelingManager getLevelingManager() { return levelingManager; }

    public CardManager getCardManager() { return cardManager; }

    public WeaponManager getWeaponManager() { return weaponManager; }

    public VialManager getVialManager() { return vialManager; }

    public HatcherEggManager getHatcherEggManager() { return hatcherEggManager; }

    public MobManager getMobManager() { return mobManager; }

    public LabManager getLabManager() { return labManager; }

    public ArenaManager getArenaManager() { return arenaManager; }

    public BossManager getBossManager() { return bossManager; }

    public PlayerScoreboardManager getPlayerScoreboardManager() { return playerScoreboardManager; }

    public BossBarManager getBossBarManager() { return bossBarManager; }

    public ItemManager getItemManager() { return itemManager; }

    public static BattleBeasts getInstance() {
        return instance;
    }
}
