package fr.arnaud.battlebeasts.managers.player;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.database.dao.PlayerProfileDAO;
import fr.arnaud.battlebeasts.models.PlayerProfile;
import fr.arnaud.battlebeasts.models.VaultItem;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class PlayerProfileManager {

    private final BattleBeasts plugin;
    private final PlayerProfileDAO dao;
    private final ConcurrentHashMap<UUID, PlayerProfile> profiles;

    public PlayerProfileManager(BattleBeasts plugin) {
        this.plugin = plugin;
        this.dao = new PlayerProfileDAO();
        this.profiles = new ConcurrentHashMap<>();
    }

    public CompletableFuture<PlayerProfile> loadProfile(UUID uuid) {
        return dao.loadProfileAsync(uuid).thenApply(profile -> {
            if (profile != null) {
                profiles.put(uuid, profile);
                plugin.getLogger().info(String.format("Successfully loaded profile for %s", uuid));
            } else {
                plugin.getLogger().log(Level.WARNING, "Failed to load profile for " + uuid);
            }
            return profile;
        });
    }

    public void unloadProfile(UUID uuid) {

        PlayerProfile profile = profiles.remove(uuid);
        if (profile != null) {
            plugin.getLogger().info(String.format("Unloaded profile for %s", uuid));
        }
    }

    public void updateVault(PlayerProfile profile, String templateId, String itemType, int quantity) {

        VaultItem existingItem = profile.getVaultContents().stream()
                .filter(item -> item.getItemTemplateId().equalsIgnoreCase(templateId))
                .findFirst().orElse(null);

        if (existingItem != null) {
            existingItem.setQuantity(existingItem.getQuantity() + quantity);
        } else {
            profile.getVaultContents().add(new VaultItem(templateId, itemType, quantity));
        }

        dao.addItemToVaultAsync(profile.getProfileId(), templateId, itemType, quantity);
    }

    public PlayerProfile getProfile(UUID uuid) {
        return profiles.get(uuid);
    }
}
