package fr.arnaud.battlebeasts.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import fr.arnaud.battlebeasts.BattleBeasts;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Level;

public class DatabaseManager {

    private final BattleBeasts plugin;
    private HikariDataSource dataSource;

    public DatabaseManager(BattleBeasts plugin) {
        this.plugin = plugin;
    }

    public void connect() {

        String host = plugin.getConfigManager().getDbHost();
        int port = plugin.getConfigManager().getDbPort();
        String database = plugin.getConfigManager().getDbName();
        String username = plugin.getConfigManager().getDbUsername();
        String password = plugin.getConfigManager().getDbPassword();

        try {

            HikariConfig config = new HikariConfig();
            config.setJdbcUrl("jdbc:postgresql://" + host + ":" + port + "/" + database);
            config.setUsername(username);
            config.setPassword(password);

            config.setMaximumPoolSize(10);
            config.setMinimumIdle(5);
            config.setConnectionTimeout(30000);
            config.setIdleTimeout(600000);
            config.setMaxLifetime(1800000);

            config.setDataSourceClassName("org.postgresql.ds.PGSimpleDataSource");
            config.addDataSourceProperty("serverName", host);
            config.addDataSourceProperty("portNumber", port);
            config.addDataSourceProperty("databaseName", database);
            config.addDataSourceProperty("user", username);
            config.addDataSourceProperty("password", password);

            dataSource = new HikariDataSource(config);
            plugin.getLogger().log(Level.INFO, "Successfully connected to the database!");
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Could not connect to the database! Disabling plugin.", e);

            BattleBeasts.getInstance().getServer().getPluginManager().disablePlugin(BattleBeasts.getInstance());
        }
    }

    public void disconnect() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            plugin.getLogger().log(Level.INFO, "Database connection pool closed.");
        }
    }

    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }
}
