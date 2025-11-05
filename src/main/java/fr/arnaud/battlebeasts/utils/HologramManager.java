package fr.arnaud.battlebeasts.utils;

import fr.arnaud.battlebeasts.BattleBeasts;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EntityType;
import org.bukkit.scheduler.BukkitRunnable;

public class HologramManager {

    public static void createDamageIndicator(Location location, double damage, boolean isCritical) {

        new BukkitRunnable() {
            @Override
            public void run() {
                Location spawnLocation = location.add(
                        (Math.random() - 0.5) * 0.5,
                        1.0,
                        (Math.random() - 0.5) * 0.5
                );

                if (location.getWorld() == null) return;
                ArmorStand armorStand = (ArmorStand) location.getWorld().spawnEntity(spawnLocation, EntityType.ARMOR_STAND);

                armorStand.setGravity(false);
                armorStand.setCanPickupItems(false);
                armorStand.setCustomNameVisible(true);
                armorStand.setVisible(false);
                armorStand.setMarker(true);

                String formattedDamage = String.format("%.1f", damage);
                if (isCritical) {
                    armorStand.setCustomName(ChatColor.GOLD + "" + ChatColor.BOLD + "CRITICAL! " + ChatColor.RED + formattedDamage);
                } else {
                    armorStand.setCustomName(ChatColor.GRAY + formattedDamage);
                }

                new BukkitRunnable() {
                    int ticksLived = 0;
                    @Override
                    public void run() {
                        if (ticksLived > 20) {
                            armorStand.remove();
                            this.cancel();
                            return;
                        }

                        armorStand.teleport(armorStand.getLocation().add(0, 0.05, 0));
                        ticksLived++;
                    }
                }.runTaskTimer(BattleBeasts.getInstance(), 0L, 1L);
            }
        }.runTask(BattleBeasts.getInstance());
    }
}
