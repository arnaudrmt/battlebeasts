package fr.arnaud.battlebeasts.database.dao;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.models.Stats;
import fr.arnaud.battlebeasts.models.cards.Card;
import org.bukkit.Bukkit;

import java.sql.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.logging.Level;

public class CardDAO {

    private final BattleBeasts plugin = BattleBeasts.getInstance();

    public void updateCardStatsAsync(Card card, Consumer<Boolean> callback) {

        CompletableFuture.supplyAsync(() -> {
            String sql = "UPDATE bb_cards SET " +
                    "experience = ?, " +
                    "bonus_health = ?, " +
                    "bonus_strength = ?, " +
                    "bonus_defense = ?, " +
                    "bonus_attack_speed = ?, " +
                    "bonus_crit_chance = ?, " +
                    "bonus_speed = ? " +
                    "WHERE id = ?;";

            try (Connection conn = plugin.getDatabaseManager().getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                Stats bonusStats = card.getBonusStats();
                stmt.setInt(1, card.getExperience());
                stmt.setInt(2, bonusStats.getHealth());
                stmt.setInt(3, bonusStats.getStrength());
                stmt.setInt(4, bonusStats.getDefense());
                stmt.setInt(5, bonusStats.getAttackSpeed());
                stmt.setInt(6, bonusStats.getCritChance());
                stmt.setInt(7, bonusStats.getSpeed());
                stmt.setInt(8, card.getDatabaseId());

                int affectedRows = stmt.executeUpdate();

                return affectedRows > 0;

            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not update card stats for card ID: " + card.getTemplateId(), e);
                return false;
            }
        }).thenAccept(success -> Bukkit.getScheduler().runTask(plugin, () -> callback.accept(success)));
    }

    public void updateCardWeaponAsync(int cardId, String weaponId, Consumer<Boolean> callback) {

        CompletableFuture.supplyAsync(() -> {

            String sql = "UPDATE bb_cards SET equipped_weapon_id = ? WHERE id = ?;";

            try (Connection conn = plugin.getDatabaseManager().getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setString(1, weaponId);
                stmt.setInt(2, cardId);

                int affectedRows = stmt.executeUpdate();

                return affectedRows > 0;

            } catch (SQLException e) {
                Bukkit.getScheduler().runTask(plugin, () ->
                        plugin.getLogger().log(Level.SEVERE, "Could not update weapon for card ID: " + cardId, e));
                return null;
            }
        }).thenAccept(success -> Bukkit.getScheduler().runTask(plugin, () -> callback.accept(success)));
    }

    public Card createNewCardForProfile(int profileId, String mobTemplateId) {
        String sql = "INSERT INTO bb_cards (profile_id, template_id) VALUES (?, ?);";

        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setInt(1, profileId);
            stmt.setString(2, mobTemplateId);
            stmt.executeUpdate();

            ResultSet generatedKeys = stmt.getGeneratedKeys();
            if (generatedKeys.next()) {
                int newCardId = generatedKeys.getInt(1);

                return new Card(newCardId, mobTemplateId, 1,
                        new Stats(0, 0, 0, 0, 0, 0), null);
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not create a new card for profile ID: " + profileId, e);
        }
        return null;
    }

    public void updateDeckSlotAsync(int profileId, int cardId, int deckSlot) {

        CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO bb_decks (profile_id, deck_slot, card_id) VALUES (?, ?, ?) " +
                    "ON CONFLICT (profile_id, deck_slot) DO UPDATE SET card_id = EXCLUDED.card_id;";

            try (Connection conn = plugin.getDatabaseManager().getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {

                stmt.setInt(1, profileId);
                stmt.setInt(2, deckSlot);
                stmt.setInt(3, cardId);
                stmt.executeUpdate();

            } catch (SQLException e) {
                Bukkit.getScheduler().runTask(plugin, () ->
                plugin.getLogger().log(Level.SEVERE, "Could not update deck slot for profile ID: " + profileId, e));
            }
        });
    }
}
