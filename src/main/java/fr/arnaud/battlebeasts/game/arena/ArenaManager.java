package fr.arnaud.battlebeasts.game.arena;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.game.arena.impl.BossArena;
import fr.arnaud.battlebeasts.game.arena.impl.PlayerArena;
import fr.arnaud.battlebeasts.managers.util.PlotManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

public class ArenaManager {

    private static final String PLAYER_WORLD = "arena_world";
    private static final String BOSS_WORLD = "arena_boss_world";

    private final BattleBeasts plugin;
    private final PlotManager arenaPlotManager;

    private final Map<UUID, AbstractArena> activeArenas = new ConcurrentHashMap<>();
    private final Queue<Player> matchmakingQueue = new ConcurrentLinkedQueue<>();

    public ArenaManager(BattleBeasts plugin) {
        this.plugin = plugin;
        this.arenaPlotManager = new PlotManager(512, "arena_schema");
    }

    public void addPlayerToQueue(Player player) {
        if (!matchmakingQueue.contains(player)) {
            matchmakingQueue.add(player);
            player.sendMessage(ChatColor.GREEN + "You have joined the matchmaking queue.");
            checkForMatch();
        }
    }

    public void removePlayerFromQueue(Player player) {
        if (matchmakingQueue.contains(player)) {
            matchmakingQueue.remove(player);
            player.sendMessage(ChatColor.RED + "You left the matchmaking queue.");
        }
    }

    private void checkForMatch() {
        if (matchmakingQueue.size() >= 2) {
            Player player1 = matchmakingQueue.poll();
            Player player2 = matchmakingQueue.poll();

            if (player1 == null || player2 == null) return;

            player1.sendMessage(ChatColor.GREEN + "Match found! Starting game against " + player2.getName());
            player2.sendMessage(ChatColor.GREEN + "Match found! Starting game against " + player1.getName());

            createPlayerArena(player1, player2);
        }
    }

    private void createPlayerArena(Player p1, Player p2) {
        World arenaWorld = Bukkit.getWorld(PLAYER_WORLD);
        if (arenaWorld == null) return;

        cleanPlayer(p1.getUniqueId());
        cleanPlayer(p2.getUniqueId());

        PlayerArena arena = new PlayerArena(arenaWorld, this.arenaPlotManager, p1, p2);
        activeArenas.put(arena.getArenaId(), arena);

        arena.start();
    }

    public void startBossFight(Player player, String bossId) {

        if (plugin.getPlayerProfileManager().getProfile(player.getUniqueId()).hasDefeatedBoss(bossId)) return;

        World arenaWorld = Bukkit.getWorld(BOSS_WORLD);
        if (arenaWorld == null) return;

        cleanPlayer(player.getUniqueId());

        BossArena arena = new BossArena(arenaWorld, this.arenaPlotManager, player, bossId);
        activeArenas.put(arena.getArenaId(), arena);

        arena.start();
    }

    private void cleanPlayer(UUID playerUUID) {
        plugin.getLabManager().freePlayerPlot(playerUUID);
        plugin.getLabManager().despawnPedestalMobs(playerUUID);
    }

    public AbstractArena getArenaByPlayer(UUID playerUUID) {
        return activeArenas.values().stream()
                .filter(arena -> arena.isPlayerInArena(playerUUID))
                .findFirst().orElse(null);
    }

    public AbstractArena getArenaByEntity(UUID entityUUID) {
        return activeArenas.values().stream()
                .filter(arena -> arena.isMobInArena(entityUUID))
                .findFirst().orElse(null);
    }

    public Map<UUID, AbstractArena> getActiveArenas() {
        return activeArenas;
    }
}
