package fr.arnaud.battlebeasts.models;

import fr.arnaud.battlebeasts.models.cards.Card;

import java.util.*;

public class PlayerProfile {

    private final UUID playerUUID;
    private final int profileId;
    private final String profileName;
    private int elo;

    private final List<Card> ownedCards;
    private final List<Card> activeDeck;

    private Set<String> defeatedBosses;
    private final List<VaultItem> vaultContents;
    private HatchingProgress hatchingProgress;

    public PlayerProfile(UUID playerUUID, int profileId, String profileName, int elo,
                         List<Card> ownedCards, List<Card> activeDeck, Set<String> defeatedBosses,
                         List<VaultItem> vaultContents, HatchingProgress hatchingProgress) {
        this.playerUUID = playerUUID;
        this.profileId = profileId;
        this.profileName = profileName;
        this.elo = elo;
        this.ownedCards = ownedCards;
        this.activeDeck = activeDeck;
        this.defeatedBosses = defeatedBosses;
        this.vaultContents = vaultContents;
        this.hatchingProgress = hatchingProgress;
    }

    public UUID getPlayerUUID() { return playerUUID; }
    public int getProfileId() { return profileId; }
    public String getProfileName() { return profileName; }
    public int getElo() { return elo; }
    public List<Card> getOwnedCards() { return ownedCards; }
    public List<Card> getActiveDeck() { return activeDeck; }
    public List<VaultItem> getVaultContents() { return vaultContents; }
    public HatchingProgress getHatchingProgress() { return hatchingProgress; }

    public boolean hasDefeatedBoss(String bossId) {
        return defeatedBosses != null && defeatedBosses.contains(bossId);
    }

    public void setElo(int elo) { this.elo = elo; }

    public void setHatchingProgress(HatchingProgress hatchingProgress) { this.hatchingProgress = hatchingProgress; }

    public void addDefeatedBoss(String bossId) {
        if (defeatedBosses == null) defeatedBosses = new HashSet<>();
        defeatedBosses.add(bossId);
    }
}
