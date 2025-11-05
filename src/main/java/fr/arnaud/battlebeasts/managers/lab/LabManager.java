package fr.arnaud.battlebeasts.managers.lab;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.managers.util.PlotManager;
import fr.arnaud.battlebeasts.models.PlayerProfile;
import fr.arnaud.battlebeasts.models.cards.Card;
import fr.arnaud.battlebeasts.utils.CombatUtils;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.stream.Collectors;

public class LabManager {

    private final BattleBeasts plugin;
    private final PlotManager plotManager;

    private final Map<UUID, List<Entity>> spawnedPedestalMobs = new ConcurrentHashMap<>();
    private final Map<UUID, Vector> playerPlots = new ConcurrentHashMap<>();

    public LabManager(BattleBeasts plugin) {
        this.plugin = plugin;
        this.plotManager = new PlotManager(256, "lab_schema");
    }

    public void onPlayerJoin(Player player) {

        Vector plotOrigin = plotManager.claimNextAvailablePlot();
        playerPlots.put(player.getUniqueId(), plotOrigin);

        player.sendMessage(ChatColor.GRAY + "Assigning you to lab plot " + plotOrigin.getBlockX() + ", " +
                plotOrigin.getBlockZ() + "...");

        player.getInventory().setItem(8, plugin.getItemManager().getJoinQueueItem());

        initializeLab(player, plotOrigin);
    }

    public void onPlayerQuit(Player player) {

        despawnPedestalMobs(player.getUniqueId());

        Vector plot = playerPlots.remove(player.getUniqueId());
        if (plot != null) {
            plotManager.freePlot(plot);
        }
    }

    public void initializeLab(Player player, Vector plotOrigin) {

        org.bukkit.World labWorld = Bukkit.getWorld("lab_world");
        if (labWorld == null) {
            plugin.getLogger().severe("Lab world not found for " + player.getName());
            player.sendMessage(ChatColor.RED + "Your lab could not be loaded. Please contact an admin.");
            return;
        }

        plotManager.pasteSchematic(labWorld, plotOrigin);

        Location spawnPoint = new Location(labWorld,
                plotOrigin.getX() - 3.5,
                plotOrigin.getY() - 1,
                plotOrigin.getZ() - 4.5,
                0, 0
                );

        player.teleport(spawnPoint);

        spawnPedestalMobs(player, plotOrigin);
    }

    public void spawnPedestalMobs(Player player, Vector plotOrigin) {

        PlayerProfile profile = plugin.getPlayerProfileManager().getProfile(player.getUniqueId());

        if (profile == null) {
            plugin.getLogger().log(Level.WARNING, "Attempted to spawn pedestal mobs for non-loaded profile: " + player.getName());
            return;
        }

        List<Card> deckCards = profile.getActiveDeck().stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        Location[] deckPedestalLocations = new Location[] {
                new Location(player.getWorld(), -1.5, 66, 0.5, 180, 0),
                new Location(player.getWorld(), -3.5, 66, 0.5, 180, 0),
                new Location(player.getWorld(), -5.5, 66, 0.5, 180, 0),
                new Location(player.getWorld(), 0.5, 66, 0.5, 180, 0),
                new Location(player.getWorld(), -7.5, 66, 0.5, 180, 0),
                new Location(player.getWorld(), -10, 66, - 2, -90, 0)
        };

        if (deckCards.isEmpty()) {
            plugin.getLogger().warning("No deck cards found for profile ID: " + profile.getProfileId());
            return;
        }

        for (int i = 0; i < deckCards.size(); i++) {
            Location baseLoc = deckPedestalLocations[i];
            Location spawnLoc = baseLoc.clone().add(plotOrigin.getX(), 0, plotOrigin.getZ());

            Card card = deckCards.get(i);
            Entity mob = plugin.getMobManager().spawnPedestalCard(card, spawnLoc);

            if (mob != null) {
                mob.setMetadata("pedestal_mob", new FixedMetadataValue(plugin, true));
                mob.setMetadata("pedestal_card_id", new FixedMetadataValue(plugin, card.getDatabaseId()));
                spawnedPedestalMobs.computeIfAbsent(player.getUniqueId(), k -> new ArrayList<>()).add(mob);
                Bukkit.getScheduler().runTaskLater(plugin, () -> CombatUtils.forceHeadRotation(mob), 1L);
            }
        }

        if (deckCards.size() == 5) {
            Card pedestalCard = profile.getOwnedCards().stream().filter(c -> !deckCards.contains(c)).findFirst().orElse(null);
            if (pedestalCard == null) return;

            Location baseLoc = deckPedestalLocations[5];
            Location spawnLoc = baseLoc.clone().add(plotOrigin.getX(), 0, plotOrigin.getZ());

            Entity mob = plugin.getMobManager().spawnPedestalCard(pedestalCard, spawnLoc);

            if (mob != null) {
                mob.setMetadata("pedestal_mob", new FixedMetadataValue(plugin, true));
                mob.setMetadata("pedestal_card_id", new FixedMetadataValue(plugin, pedestalCard.getDatabaseId()));
                spawnedPedestalMobs.computeIfAbsent(player.getUniqueId(), k -> new ArrayList<>()).add(mob);
                Bukkit.getScheduler().runTaskLater(plugin, () -> CombatUtils.forceHeadRotation(mob), 1L);
            }
        }
    }

    public void despawnPedestalMobs(UUID playerUUID) {
        List<Entity> mobs = spawnedPedestalMobs.remove(playerUUID);
        if (mobs != null) {
            for (Entity mob : mobs) {
                if (mob != null && mob.isValid()) {
                    mob.remove();
                }
            }
        }
    }

    public void despawnAllPedestalMobs() {
        List<Entity> allEntities = spawnedPedestalMobs.values().stream().flatMap(List::stream)
                .collect(Collectors.toList());
        for (Entity mob : allEntities) {
            if (mob != null && mob.isValid()) {
                mob.remove();
            }
        }
    }

    public void freePlayerPlot(UUID playerUUID) {
        if (!playerPlots.containsKey(playerUUID)) return;
        plotManager.freePlot(playerPlots.get(playerUUID));
        playerPlots.remove(playerUUID);
    }

    public void respawnPedestalMob(Player player, Entity oldMob, Card updatedCard) {
        if (oldMob == null || !oldMob.isValid()) return;

        List<Entity> playerMobs = spawnedPedestalMobs.get(player.getUniqueId());
        if (playerMobs == null) return;

        playerMobs.remove(oldMob);
        oldMob.remove();

        Entity newMob = plugin.getMobManager().spawnPedestalCard(updatedCard, oldMob.getLocation());
        if (newMob != null) {
            newMob.setMetadata("pedestal_mob", new FixedMetadataValue(plugin, true));
            newMob.setMetadata("pedestal_card_id", new FixedMetadataValue(plugin, updatedCard.getDatabaseId()));
            playerMobs.add(newMob);
        }
    }

    public void respawnPedestalMobs(Player player) {
        despawnPedestalMobs(player.getUniqueId());
        spawnPedestalMobs(player, playerPlots.get(player.getUniqueId()));
    }

    public Map<UUID, Vector> getPlayerPlots() {
        return playerPlots;
    }
}
