package fr.arnaud.battlebeasts.game.ability.berserker;

import fr.arnaud.battlebeasts.game.ability.WeaponAbility;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CleaveAbility implements WeaponAbility {

    private final Map<UUID, Integer> attackCounts = new HashMap<>();

    @Override
    public double onAttack(IBattleBeast attacker, IBattleBeast victim, double currentDamage) {
        if (attacker == null || attacker.getBukkitEntity() == null) return currentDamage;

        UUID id = attacker.getBukkitEntity().getUniqueId();
        int count = attackCounts.getOrDefault(id, 0) + 1;

        if (count >= 4) {
            attackCounts.put(id, 0);
            LivingEntity attackerEntity = (LivingEntity) attacker.getBukkitEntity();

            List<Entity> enemies = attacker.getEnemyTargets();
            for (Entity enemy : enemies) {
                if (enemy == null || enemy.equals(victim.getBukkitEntity())) continue;
                if(enemy.getLocation().distanceSquared(attackerEntity.getLocation()) < 16) {
                    Vector toEnemy = enemy.getLocation().toVector().subtract(attackerEntity.getLocation().toVector());
                    if (attackerEntity.getLocation().getDirection().dot(toEnemy) > 0) {
                        ((LivingEntity) enemy).damage(currentDamage * 0.5);
                    }
                }
            }
            attackerEntity.getWorld().playSound(attackerEntity.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 1f);
        } else {
            attackCounts.put(id, count);
        }
        return currentDamage;
    }
}