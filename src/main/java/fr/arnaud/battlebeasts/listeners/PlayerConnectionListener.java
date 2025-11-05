package fr.arnaud.battlebeasts.listeners;

import fr.arnaud.battlebeasts.BattleBeasts;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

public class PlayerConnectionListener implements Listener {

    private final BattleBeasts plugin = BattleBeasts.getInstance();

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {

        Player player = event.getPlayer();
        player.getInventory().clear();
        event.setJoinMessage(null);

        plugin.getPlayerProfileManager().loadProfile(player.getUniqueId())
                .thenAccept(profile -> Bukkit.getScheduler().runTask(plugin, () -> {
                    if (profile != null) {
                        player.sendMessage(ChatColor.GRAY + "Profile loaded! Teleporting to your lab...");
                        plugin.getLabManager().onPlayerJoin(player);
                    } else {
                        player.sendMessage(ChatColor.RED + "Could not load your BattleBeasts profile. Please relog.");
                    }
        }));
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID playerUUID = player.getUniqueId();
        event.setQuitMessage(null);

        plugin.getArenaManager().removePlayerFromQueue(player);
        plugin.getLabManager().onPlayerQuit(player);
        plugin.getPlayerProfileManager().unloadProfile(playerUUID);
    }
}
