package fr.arnaud.battlebeasts.game.arena;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

public class ArenaListener implements Listener {

    private final BattleBeasts plugin = BattleBeasts.getInstance();

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {

        AbstractArena arena = plugin.getArenaManager().getArenaByPlayer(event.getPlayer().getUniqueId());
        if (arena != null) {
            arena.onPlayerQuit(event.getPlayer());
        }
    }

    @EventHandler
    public void onCardPlace(PlayerInteractEvent event) {
        AbstractArena arena = plugin.getArenaManager().getArenaByPlayer(event.getPlayer().getUniqueId());

        if (arena != null) {
            arena.onCardPlace(event);
        }
    }

    @EventHandler
    public void onEntityDamage(EntityDamageEvent event) {

        if (event.getEntity().isDead() || !event.getEntity().isValid()) return;
        if (plugin.getArenaManager().getArenaByEntity(event.getEntity().getUniqueId()) == null ||
            event.getCause().equals(EntityDamageEvent.DamageCause.ENTITY_ATTACK)) return;

        event.setCancelled(true);

        AbstractArena arena = plugin.getArenaManager().getArenaByEntity(event.getEntity().getUniqueId());

        if (arena == null) return;

        UUID mobOwner = arena.getMobOwner(event.getEntity().getUniqueId());

        if (((LivingEntity) event.getEntity()).getHealth() - event.getDamage() <= 0) {
            arena.onMobDeath(mobOwner, event.getEntity());
        } else {
            ((IBattleBeast) ((CraftEntity) event.getEntity()).getHandle()).setTrueCurrentHealth(
                    ((IBattleBeast) ((CraftEntity) event.getEntity()).getHandle()).getTrueCurrentHealth() - event.getDamage());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCustomDamage(EntityDamageByEntityEvent event) {

        if (event.getDamager().isDead() || !event.getDamager().isValid() ||
                event.getEntity().isDead() || !event.getEntity().isValid()) return;

        Entity damager = event.getDamager();
        if (damager instanceof Projectile && ((Projectile) damager).getShooter() instanceof Entity) {
            damager = (Entity) ((Projectile) damager).getShooter();
        }

        AbstractArena arena = plugin.getArenaManager().getArenaByEntity(damager.getUniqueId());
        if (arena == null) return;

        event.setCancelled(true);
        arena.onDamageInArena((LivingEntity) damager, (LivingEntity) event.getEntity());
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {

        if (event.getEntity().isDead() || !event.getEntity().isValid()) return;

        Projectile projectile = event.getEntity();
        if (!(projectile.getShooter() instanceof Entity)) return;

        Entity shooter = (Entity) projectile.getShooter();

        AbstractArena arena = plugin.getArenaManager().getArenaByEntity(shooter.getUniqueId());

        if (arena != null) {
            arena.onProjectileHit(event);
        }
    }
}
