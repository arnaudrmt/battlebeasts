package fr.arnaud.battlebeasts.game.ability.support;

import fr.arnaud.battlebeasts.game.ability.WeaponAbility;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import fr.arnaud.battlebeasts.utils.CombatUtils;
import fr.arnaud.battlebeasts.utils.ParticlePacketUtils;
import org.bukkit.Particle;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ManaBurnAbility implements WeaponAbility {

    private final Map<UUID, Long> cooldownMap = new HashMap<>();
    private final long cooldownMillis;

    public ManaBurnAbility(long cooldownSeconds) {
        this.cooldownMillis = cooldownSeconds * 1000L;
    }

    @Override
    public boolean performActiveAbility(LivingEntity attacker, LivingEntity target) {
        if (attacker == null || !attacker.isValid()) return false;

        UUID attackerId = attacker.getUniqueId();
        long currentTime = System.currentTimeMillis();
        if(cooldownMap.containsKey(attackerId) && currentTime - cooldownMap.get(attackerId) < cooldownMillis) return false;

        cooldownMap.put(attackerId, currentTime);

        LivingEntity strongestEnemy = null;
        double highestStrength = -1;

        for (Entity enemy : ((IBattleBeast) attacker).getEnemyTargets()) {
            if(enemy == null || !enemy.isValid()) continue;

            IBattleBeast beast = (IBattleBeast) ((CraftEntity) enemy).getHandle();
            double strength = beast.getCard() != null ? CombatUtils.calculateLiveStats(beast.getCard()).getStrength() : 0;

            if (strength > highestStrength) {
                highestStrength = strength;
                strongestEnemy = (LivingEntity) enemy;
            }
        }

        if (strongestEnemy != null && strongestEnemy.isValid()) {
            strongestEnemy.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 60, 2));
            ParticlePacketUtils.displayParticle(strongestEnemy.getLocation().add(0, 1, 0), Particle.SPELL_WITCH,
                    20, 0.5F, 0.5F, 0.5F, 0);
        }
        return true;
    }
}