package fr.arnaud.battlebeasts.game.ability.tank;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.game.ability.WeaponAbility;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import fr.arnaud.battlebeasts.utils.ParticleUtils;
import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SeismicSlamAbility implements WeaponAbility {

    private final Map<UUID, Long> cooldownMap = new HashMap<>();
    private final long cooldownMillis;

    public SeismicSlamAbility(long cooldownSeconds) {
        this.cooldownMillis = cooldownSeconds * 1000L;
    }

    @Override
    public boolean performActiveAbility(LivingEntity attacker, LivingEntity target) {
        if(attacker == null || target == null || !attacker.isValid() || !target.isValid()) return false;

        UUID attackerId = attacker.getUniqueId();
        long currentTime = System.currentTimeMillis();
        if(cooldownMap.containsKey(attackerId) && currentTime - cooldownMap.get(attackerId) < cooldownMillis) return false;

        cooldownMap.put(attackerId, currentTime);

        Vector direction = target.getLocation().toVector().subtract(attacker.getLocation().toVector()).normalize();
        attacker.setVelocity(direction.multiply(0.8).setY(0.6));

        Bukkit.getScheduler().runTaskTimer(BattleBeasts.getInstance(), () -> {
            if(!attacker.isValid()) return;
            if (attacker.isOnGround()) {
                ParticleUtils.createImpactSphere(attacker.getLocation(), Particle.CRIT,
                        4.0, 10, 20);
                attacker.getWorld().playSound(attacker.getLocation(),
                        Sound.ENTITY_GENERIC_EXPLODE, 1f, 1f);

                for (Entity enemy : ((IBattleBeast) attacker).getEnemyTargets()) {
                    if(enemy == null || !enemy.isValid()) continue;
                    if (enemy.getLocation().distanceSquared(attacker.getLocation()) < 16) {
                        ((LivingEntity) enemy).addPotionEffect(new PotionEffect(PotionEffectType.SLOW,
                                30, 7, true));
                    }
                }
            }
        }, 5L, 1L);
        return true;
    }
}