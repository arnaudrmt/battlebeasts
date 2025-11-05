package fr.arnaud.battlebeasts.database.dao;

import fr.arnaud.battlebeasts.BattleBeasts;
import org.bukkit.Bukkit;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public class TableSetupDAO {

    private final BattleBeasts plugin = BattleBeasts.getInstance();

    public void createTables() {

        CompletableFuture.runAsync(() -> {
            try(Connection conn = plugin.getDatabaseManager().getConnection();
                Statement stmt = conn.createStatement()) {

                stmt.executeUpdate(
                        "CREATE TABLE IF NOT EXISTS bb_players (" +
                                "uuid UUID PRIMARY KEY, " +
                                "last_known_name VARCHAR(16) NOT NULL" +
                                ");"
                );

                stmt.executeUpdate(
                        "CREATE TABLE IF NOT EXISTS bb_profiles (" +
                                "id SERIAL PRIMARY KEY, " +
                                "player_uuid UUID REFERENCES bb_players(uuid) ON DELETE CASCADE, " +
                                "profile_name VARCHAR(50) NOT NULL, " +
                                "elo INTEGER DEFAULT 1000, " +
                                "created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP, " +
                                "last_used_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP, " +
                                "UNIQUE(player_uuid, profile_name)" +
                                ");"
                );

                stmt.executeUpdate(
                        "CREATE TABLE IF NOT EXISTS bb_cards (" +
                                "id SERIAL PRIMARY KEY, " +
                                "profile_id INTEGER REFERENCES bb_profiles(id) ON DELETE CASCADE, " +
                                "template_id VARCHAR(50) NOT NULL, " +
                                "equipped_weapon_id VARCHAR(50) NULL, " +
                                "experience INTEGER DEFAULT 0, " +
                                "bonus_health INTEGER DEFAULT 0, " +
                                "bonus_strength INTEGER DEFAULT 0, " +
                                "bonus_defense INTEGER DEFAULT 0, " +
                                "bonus_attack_speed INTEGER DEFAULT 0, " +
                                "bonus_crit_chance INTEGER DEFAULT 0, " +
                                "bonus_speed INTEGER DEFAULT 0" +
                                ");"
                );

                stmt.executeUpdate(
                        "CREATE TABLE IF NOT EXISTS bb_decks (" +
                                "profile_id INTEGER REFERENCES bb_profiles(id) ON DELETE CASCADE, " +
                                "card_id INTEGER REFERENCES bb_cards(id) ON DELETE CASCADE, " +
                                "deck_slot INTEGER NOT NULL, " +
                                "PRIMARY KEY (profile_id, card_id), " +
                                "UNIQUE (profile_id, deck_slot)" +
                                ");"
                );

                stmt.executeUpdate(
                        "CREATE TABLE IF NOT EXISTS bb_vault_items (" +
                                "profile_id INTEGER REFERENCES bb_profiles(id) ON DELETE CASCADE, " +
                                "item_template_id VARCHAR(50) NOT NULL, " +
                                "item_type VARCHAR(10) NOT NULL, " +
                                "quantity INTEGER NOT NULL DEFAULT 1, " +
                                "PRIMARY KEY (profile_id, item_template_id)" +
                                ");"
                );

                stmt.executeUpdate(
                        "CREATE TABLE IF NOT EXISTS bb_defeated_bosses (" +
                                "profile_id INTEGER REFERENCES bb_profiles(id) ON DELETE CASCADE, " +
                                "boss_id VARCHAR(50) NOT NULL, " +
                                "PRIMARY KEY (profile_id, boss_id)" +
                                ");"
                );

                stmt.executeUpdate(
                        "CREATE TABLE IF NOT EXISTS bb_hatching (" +
                                "profile_id INTEGER PRIMARY KEY REFERENCES bb_profiles(id) ON DELETE CASCADE, " +
                                "egg_id VARCHAR(50) NOT NULL, " +
                                "hatch_finish_time TIMESTAMP WITH TIME ZONE NOT NULL" +
                                ");"
                );

                plugin.getLogger().log(Level.INFO, "Database tables verified/created successfully.");

                stmt.executeUpdate(
                        "CREATE INDEX IF NOT EXISTS idx_profiles_player_uuid ON bb_profiles(player_uuid);"
                );

                stmt.executeUpdate(
                        "CREATE INDEX IF NOT EXISTS idx_cards_profile_id ON bb_cards(profile_id);"
                );

                plugin.getLogger().log(Level.INFO, "Performance indexes verified.");

            } catch (SQLException e) {
                Bukkit.getScheduler().runTask(plugin, () ->
                plugin.getLogger().log(Level.SEVERE, "Could not create database tables!", e));
            }
        });
    }
}
