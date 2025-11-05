package fr.arnaud.battlebeasts.game.ability.mage;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.game.ability.WeaponAbility;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import fr.arnaud.battlebeasts.utils.ParticlePacketUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;

import java.util.*;

public class MeteorShowerAbility implements WeaponAbility {

    private final Map<UUID, Long> cooldownMap = new HashMap<>();
    private final long cooldownMillis;

    public MeteorShowerAbility(long cooldownSeconds) {
        this.cooldownMillis = cooldownSeconds * 1000L;
    }

    @Override
    public boolean performActiveAbility(LivingEntity attacker, LivingEntity target) {
        if(attacker == null || !attacker.isValid()) return false;

        UUID attackerId = attacker.getUniqueId();
        long currentTime = System.currentTimeMillis();
        if(cooldownMap.containsKey(attackerId) && currentTime - cooldownMap.get(attackerId) < cooldownMillis) return false;

        cooldownMap.put(attackerId, currentTime);

        IBattleBeast attackerBeast = (IBattleBeast) ((CraftEntity) attacker).getHandle();
        List<Entity> enemies = new ArrayList<>(attackerBeast.getEnemyTargets());

        enemies.removeIf(e -> e == null || !e.isValid());
        Collections.shuffle(enemies);

        for (int i = 0; i < Math.min(3, enemies.size()); i++) {
            LivingEntity enemyTarget = (LivingEntity) enemies.get(i);
            Location strikeLoc = enemyTarget.getLocation().clone();

            Bukkit.getScheduler().runTaskLater(BattleBeasts.getInstance(), () -> {
                if (strikeLoc.getWorld() == null) return;

                ParticlePacketUtils.displayParticle(strikeLoc.clone().add(0, 5, 0), Particle.LAVA,
                        20, 0.5F, 2.5F, 0.5F, 0);
                strikeLoc.getWorld().playSound(strikeLoc, Sound.ENTITY_GENERIC_EXPLODE, 1f, 1.5f);

                for (Entity nearby : ((IBattleBeast) attacker).getEnemyTargets()) {
                    if (nearby == null || !nearby.isValid()) continue;
                    if (nearby.getLocation().distanceSquared(strikeLoc) < 4) {
                        ((LivingEntity) nearby).damage(40.0);
                    }
                }
            }, 20L + (i * 5L));
        }
        return true;
    }
}