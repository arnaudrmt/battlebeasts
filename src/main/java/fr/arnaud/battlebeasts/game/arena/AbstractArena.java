package fr.arnaud.battlebeasts.game.arena;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.managers.util.PlotManager;
import fr.arnaud.battlebeasts.utils.TitleUtils;
import org.bukkit.*;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.stream.Collectors;

public abstract class AbstractArena {

    private static final long PLACEMENT_TICK_INTERVAL = 20L;
    private static final int PLACEMENT_COUNTDOWN_WARNING = 5;

    protected final BattleBeasts plugin = BattleBeasts.getInstance();
    protected final UUID arenaId = UUID.randomUUID();
    protected final PlotManager plotManager;
    protected final World world;
    protected final Vector plotOrigin;

    protected enum GameState { PLACEMENT, BATTLE, FINISHED }
    protected GameState currentState = GameState.PLACEMENT;

    private final Map<UUID, UUID> mobToOwner = new ConcurrentHashMap<>();
    protected final Map<UUID, List<Entity>> spawnedMobs = new ConcurrentHashMap<>();

    private BukkitTask placementTimer;

    public AbstractArena(World world, PlotManager plotManager) {
        this.plotManager = Objects.requireNonNull(plotManager, "PlotManager cannot be null");
        this.world = Objects.requireNonNull(world, "World cannot be null");
        this.plotOrigin = plotManager.claimNextAvailablePlot();

        try {
            plotManager.pasteSchematic(world, plotOrigin);
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to paste schematic for arena " + arenaId, e);
        }
    }

    public abstract void start();
    public abstract void endBattle(UUID winnerUUID, UUID loserUUID);
    public abstract void onPlayerQuit(Player player);
    public abstract void onCardPlace(PlayerInteractEvent event);
    public abstract void onDamageInArena(LivingEntity attacker, LivingEntity victim);
    public abstract void onProjectileHit(ProjectileHitEvent event);
    protected abstract void startBattlePhase();
    protected abstract boolean hasEveryonePlaced();

    public abstract List<Player> getPlayers();
    public final UUID getArenaId() { return arenaId; }
    public final World getWorld() { return world; }
    public final Vector getPlotOrigin() { return plotOrigin; }
    public final Location getCenterLocation() { return plotOrigin.toLocation(world); }

    protected void registerSpawnedMob(@Nonnull UUID owner, @Nonnull Entity mob) {
        spawnedMobs.computeIfAbsent(owner, k -> new ArrayList<>()).add(mob);
        mobToOwner.put(mob.getUniqueId(), owner);
    }

    protected void startPlacementPhase(int durationSeconds) {
        this.placementTimer = new BukkitRunnable() {
            int timeLeft = durationSeconds;

            @Override
            public void run() {
                if (timeLeft <= 0 || hasEveryonePlaced()) {
                    startBattlePhase();
                    this.cancel();
                    return;
                }

                if (timeLeft <= PLACEMENT_COUNTDOWN_WARNING) {
                    String title = ChatColor.RED.toString() + timeLeft;
                    getPlayers().forEach(player -> {
                        TitleUtils.sendTitle(player, title, "", 5, 10, 5);
                        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1f);
                    });
                }

                timeLeft--;
            }
        }.runTaskTimer(plugin, 0L, PLACEMENT_TICK_INTERVAL);
    }

    public void onMobDeath(@Nullable UUID owner, @Nullable Entity deadMob) {
        if (owner == null || deadMob == null) return;

        mobToOwner.remove(deadMob.getUniqueId());

        List<Entity> mobs = spawnedMobs.get(owner);
        if (mobs != null) {
            mobs.remove(deadMob);
            if (mobs.isEmpty()) {
                checkForWinner(owner);
            }
        }
    }

    protected void checkForWinner(UUID losingOwner) {

        spawnedMobs.keySet().stream()
                .filter(uuid -> !uuid.equals(losingOwner))
                .findFirst()
                .ifPresent(winner -> endBattle(winner, losingOwner));
    }

    public void cleanUp() {

        if (placementTimer != null && !placementTimer.isCancelled()) {
            placementTimer.cancel();
        }

        Bukkit.getScheduler().runTask(plugin, () -> {
            spawnedMobs.values().stream()
                    .filter(Objects::nonNull)
                    .flatMap(Collection::stream)
                    .filter(Objects::nonNull)
                    .forEach(entity -> {
                        if (entity.isValid()) {
                            entity.remove();
                        }
                    });

            spawnedMobs.clear();
            mobToOwner.clear();

            try {
                plotManager.freePlot(plotOrigin);
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Failed to free plot for arena " + arenaId, e);
            }

            plugin.getArenaManager().getActiveArenas().remove(arenaId);
        });
    }

    @Nullable
    public UUID getMobOwner(UUID entityUUID) {
        return mobToOwner.get(entityUUID);
    }

    public boolean isMobInArena(UUID entityUUID) {
        return mobToOwner.containsKey(entityUUID);
    }

    public boolean isPlayerInArena(UUID playerUUID) {
        return getPlayers().stream().anyMatch(p -> p.getUniqueId().equals(playerUUID));
    }

    public List<Entity> getAllMobs() {
        return spawnedMobs.values().stream()
                .flatMap(Collection::stream)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }
}
