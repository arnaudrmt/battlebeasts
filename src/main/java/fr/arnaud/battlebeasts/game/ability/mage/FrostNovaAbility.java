package fr.arnaud.battlebeasts.game.ability.mage;

import fr.arnaud.battlebeasts.game.ability.WeaponAbility;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import fr.arnaud.battlebeasts.utils.ParticleUtils;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftLivingEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class FrostNovaAbility implements WeaponAbility {

    private final Map<UUID, Long> cooldownMap = new HashMap<>();

    private final long cooldownMillis;

    public FrostNovaAbility(long cooldownSeconds) {
        this.cooldownMillis = cooldownSeconds * 1000L;
    }

    @Override
    public boolean performActiveAbility(LivingEntity attacker, LivingEntity target) {
        if(attacker == null || !attacker.isValid()) return false;

        UUID attackerId = attacker.getUniqueId();
        long currentTime = System.currentTimeMillis();
        if(cooldownMap.containsKey(attackerId) && currentTime - cooldownMap.get(attackerId) < cooldownMillis) return false;

        cooldownMap.put(attackerId, currentTime);

        Location center = attacker.getLocation();
        if(center.getWorld() == null) return false;

        ParticleUtils.createImpactSphere(center, Particle.SNOWBALL, 6.0, 10, 30);
        center.getWorld().playSound(center, Sound.BLOCK_GLASS_BREAK, 1f, 1f);

        Object nmsEntity = ((CraftLivingEntity) attacker).getHandle();

        if (nmsEntity instanceof IBattleBeast) {
            IBattleBeast attackerBeast = (IBattleBeast) nmsEntity;

            for (Entity enemy : attackerBeast.getEnemyTargets()) {
                if (enemy == null || !enemy.isValid()) continue;
                if (enemy.getLocation().distanceSquared(center) < 36) {
                    ((LivingEntity) enemy).addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 60, 2));
                }
            }
        }
        return true;
    }
}