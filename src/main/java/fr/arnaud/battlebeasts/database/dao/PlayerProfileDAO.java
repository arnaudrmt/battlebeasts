package fr.arnaud.battlebeasts.database.dao;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.models.HatchingProgress;
import fr.arnaud.battlebeasts.models.PlayerProfile;
import fr.arnaud.battlebeasts.models.Stats;
import fr.arnaud.battlebeasts.models.VaultItem;
import fr.arnaud.battlebeasts.models.cards.Card;
import org.bukkit.Bukkit;

import java.sql.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public class PlayerProfileDAO {

    private final BattleBeasts plugin = BattleBeasts.getInstance();

    public CompletableFuture<PlayerProfile> loadProfileAsync(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            try(Connection conn = plugin.getDatabaseManager().getConnection()) {
                return findOrCreatePlayerAndLoadProfile(conn, uuid);
            } catch (SQLException e) {
                Bukkit.getScheduler().runTask(plugin, () ->
                        plugin.getLogger().log(Level.SEVERE, "A major database error occurred loading profile for " + uuid, e));
                return null;
            }
        });
    }

    private PlayerProfile findOrCreatePlayerAndLoadProfile(Connection conn, UUID uuid) throws SQLException {

        String playerName = Bukkit.getOfflinePlayer(uuid).getName();
        try (PreparedStatement stmt = conn.prepareStatement(
                "INSERT INTO bb_players (uuid, last_known_name) VALUES (?, ?) " +
                        "ON CONFLICT (uuid) DO UPDATE SET last_known_name = EXCLUDED.last_known_name;")) {
            stmt.setObject(1, uuid);
            stmt.setObject(2, playerName);
            stmt.executeUpdate();
        }

        int profileId = -1;
        String profileName = "default";
        int elo = 1000;

        try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT id, profile_name, elo FROM bb_profiles WHERE player_uuid = ? ORDER BY last_used_at DESC LIMIT 1;")) {
            stmt.setObject(1, uuid);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    profileId = rs.getInt("id");
                    profileName = rs.getString("profile_name");
                    elo = rs.getInt("elo");
                }
            }
        }


        List<Card> ownedCards = loadCardsForProfile(conn, profileId);
        List<Card> activeDeck = new ArrayList<>(Arrays.asList(new Card[5]));
        List<VaultItem> vaultContents = loadVaultForProfile(conn, profileId);

        if (profileId == -1) {
            plugin.getLogger().log(Level.INFO, "No profile found for " + playerName + ". Creating a new one.");

            try (PreparedStatement stmt = conn.prepareStatement("INSERT INTO bb_profiles (player_uuid, profile_name) VALUES (?, ?) RETURNING id;",
                    Statement.RETURN_GENERATED_KEYS)) {
                stmt.setObject(1, uuid);
                stmt.setObject(2, profileName);
                stmt.execute();
                try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        profileId = generatedKeys.getInt(1);
                    }
                }
            }

            List<Card> starterCards = createStarterCards(conn, profileId);

            ownedCards.addAll(starterCards);
            setDefaultDeck(conn, profileId, starterCards);
        }

        try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT card_id, deck_slot FROM bb_decks WHERE profile_id = ?;"
        )) {
            stmt.setInt(1, profileId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    int cardIdFromDeck = rs.getInt("card_id");
                    int deckSlot = rs.getInt("deck_slot");

                    Card cardForDeck = ownedCards.stream()
                            .filter(c -> c.getDatabaseId() == cardIdFromDeck)
                            .findFirst().orElse(null);

                    if (cardForDeck != null && deckSlot >= 1 && deckSlot <= 5) {
                        activeDeck.set(deckSlot - 1, cardForDeck);
                    }
                }
            }
        }

        Set<String> defeatedBoss = loadDefeatedBossesForProfile(conn, profileId);
        HatchingProgress hatchingProgress = loadHatchingProgress(conn, profileId);

        return new PlayerProfile(uuid, profileId, profileName, elo, ownedCards, activeDeck,
                defeatedBoss, vaultContents, hatchingProgress);
    }

    private List<Card> createStarterCards(Connection conn, int profileId) {
        List<Card> createdCards = new ArrayList<>();
        String[] startCardTemplates = {"skeleton", "zombie", "witch"};
        String sql = "INSERT INTO bb_cards (profile_id, template_id) VALUES (?, ?);";

        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (String cardTemplateId : startCardTemplates) {
                stmt.setInt(1, profileId);
                stmt.setString(2, cardTemplateId);
                stmt.executeUpdate();

                try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        int cardDbId = generatedKeys.getInt(1);
                        createdCards.add(new Card(cardDbId, cardTemplateId, 1,
                                new Stats(0, 0, 0, 0, 0, 0), null));
                    }
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not create starter cards for profile ID: " + profileId, e);
        }
        return createdCards;
    }

    private void setDefaultDeck(Connection conn, int profileId, List<Card> starterCards) throws SQLException {
        String sql = "INSERT INTO bb_decks (profile_id, card_id, deck_slot) VALUES (?, ?, ?);";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {

            for (int i = 0; i < Math.min(starterCards.size(), 3); i++) {
                Card card = starterCards.get(i);
                stmt.setInt(1, profileId);
                stmt.setInt(2, card.getDatabaseId());
                stmt.setInt(3, i + 1); // Deck slots are 1, 2, 3
                stmt.addBatch();
            }
            stmt.executeBatch();
        }
    }

    private List<Card> loadCardsForProfile(Connection conn, int profileId) throws SQLException {
        List<Card> cards = new ArrayList<>();
        String sql = "SELECT * FROM bb_cards WHERE profile_id = ?;";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, profileId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Stats bonusStats = new Stats(
                            rs.getInt("bonus_health"),
                            rs.getInt("bonus_strength"),
                            rs.getInt("bonus_defense"),
                            rs.getInt("bonus_attack_speed"),
                            rs.getInt("bonus_crit_chance"),
                            rs.getInt("bonus_speed")
                    );
                    Card card = new Card(
                            rs.getInt("id"),
                            rs.getString("template_id"),
                            rs.getInt("experience"),
                            bonusStats,
                            rs.getString("equipped_weapon_id")
                    );
                    cards.add(card);
                }
            }
        }

        return cards;
    }

    public List<VaultItem> loadVaultForProfile(Connection conn, int profileId) throws SQLException {
        List<VaultItem> vault = new ArrayList<>();
        String sql = "SELECT item_template_id, item_type, quantity FROM bb_vault_items WHERE profile_id = ?;";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, profileId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    vault.add(new VaultItem(
                            rs.getString("item_template_id"),
                            rs.getString("item_type"),
                            rs.getInt("quantity")
                    ));
                }
            }
        }
        return vault;
    }

    public void updatePostMatchStats(UUID winnerUUID, UUID loserUUID, int eloChange, Map<Integer, Integer> expGains) {

        CompletableFuture.runAsync(() -> {
            try (Connection conn = plugin.getDatabaseManager().getConnection()) {
                String sql = "UPDATE bb_profiles SET elo = elo + ? WHERE player_uuid = (SELECT uuid FROM bb_players WHERE uuid = ?)";
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setInt(1, eloChange);
                    stmt.setObject(2, winnerUUID);
                    stmt.addBatch();
                    stmt.setInt(1, -eloChange);
                    stmt.setObject(2, loserUUID);
                    stmt.addBatch();
                    stmt.executeBatch();
                }

                String sql2 = "UPDATE bb_cards SET experience = experience + ? WHERE id = ?";
                try (PreparedStatement stmt = conn.prepareStatement(sql2)) {
                    for (Map.Entry<Integer, Integer> entry : expGains.entrySet()) {
                        stmt.setInt(1, entry.getValue());
                        stmt.setInt(2, entry.getKey());
                        stmt.addBatch();
                    }
                    stmt.executeBatch();
                }
            } catch (SQLException e) {
                Bukkit.getScheduler().runTask(plugin, () ->
                    plugin.getLogger().log(Level.WARNING,
                            "Could not update elo for winner:" + winnerUUID + " and loser:" + loserUUID, e)
                );
            }
        });
    }

    public CompletableFuture<Void> addItemToVaultAsync(int profileId, String templateId, String itemType, int quantity) {

        return CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO bb_vault_items (profile_id, item_template_id, item_type, quantity) " +
                    "VALUES (?, ?, ?, ?) " +
                    "ON CONFLICT (profile_id, item_template_id) DO UPDATE SET quantity = " +
                    "bb_vault_items.quantity + EXCLUDED.quantity;";

            try (Connection conn = plugin.getDatabaseManager().getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, profileId);
                stmt.setString(2, templateId);
                stmt.setString(3, itemType);
                stmt.setInt(4, quantity);
                stmt.executeUpdate();
            } catch (SQLException e) {
                Bukkit.getScheduler().runTask(plugin, () ->
                    plugin.getLogger().log(Level.WARNING, "Could not add item to vault of profile " + profileId, e));
            }
        });
    }

    private Set<String> loadDefeatedBossesForProfile(Connection conn, int profileId) {
        Set<String> defeated = new HashSet<>();
        String sql = "SELECT boss_id FROM bb_defeated_bosses WHERE profile_id = ?;";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, profileId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    defeated.add(rs.getString("boss_id"));
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Could not load defeated bosses for profile ID: " + profileId, e);
        }
        return defeated;
    }

    public void addDefeatedBossAsync(int profileId, String bossId) {

        CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO bb_defeated_bosses (profile_id, boss_id) VALUES (?, ?) ON CONFLICT DO NOTHING;";
            try (Connection conn = plugin.getDatabaseManager().getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, profileId);
                stmt.setString(2, bossId);
                stmt.executeUpdate();
            } catch (SQLException e) {
                Bukkit.getScheduler().runTask(plugin, () ->
                plugin.getLogger().log(Level.WARNING, "Could not add defeated bosses for profile ID: " + profileId, e));
            }
        });
    }

    private HatchingProgress loadHatchingProgress(Connection conn, int profileId) {

        String sql = "SELECT egg_id, hatch_finish_time FROM bb_hatching WHERE profile_id = ?;";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, profileId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new HatchingProgress(rs.getString("egg_id"),
                            rs.getTimestamp("hatch_finish_time"));
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.WARNING, "Could not load hatching progress for profile ID: " + profileId, e);
        }
        return null;
    }

    public void saveHatchingProgressAsync(int profileId, String eggId, Timestamp finishTime) {

        CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO bb_hatching (profile_id, egg_id, hatch_finish_time) VALUES (?, ?, ?) " +
                    "ON CONFLICT (profile_id) DO UPDATE SET egg_id = EXCLUDED.egg_id, hatch_finish_time = " +
                    "EXCLUDED.hatch_finish_time";
            try (Connection conn = plugin.getDatabaseManager().getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, profileId);
                stmt.setString(2, eggId);
                stmt.setTimestamp(3, finishTime);
                stmt.executeUpdate();
            } catch (SQLException e) {
                Bukkit.getScheduler().runTask(plugin, () ->
                    plugin.getLogger().log(Level.WARNING, "Could not save hatching progress for profile ID: " + profileId, e));
            }
        });

    }

    public void clearHatchingProgressAsync(int profileId) {

        CompletableFuture.runAsync(() -> {
            String sql = "DELETE FROM bb_hatching WHERE profile_id = ?;";
            try (Connection conn = plugin.getDatabaseManager().getConnection();
                 PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, profileId);
                stmt.executeUpdate();
            } catch (SQLException e) {
                Bukkit.getScheduler().runTask(plugin, () ->
                plugin.getLogger().log(Level.WARNING, "Could not clear hatching progress for profile ID: " + profileId, e));
            }
        });
    }
}
