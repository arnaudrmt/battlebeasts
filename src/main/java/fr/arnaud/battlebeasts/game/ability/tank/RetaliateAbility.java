package fr.arnaud.battlebeasts.game.ability.tank;

import fr.arnaud.battlebeasts.game.ability.WeaponAbility;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import org.bukkit.Sound;
import org.bukkit.entity.LivingEntity;

import java.util.Random;

public class RetaliateAbility implements WeaponAbility {

    @Override
    public double onDamaged(IBattleBeast victim, IBattleBeast attacker, double incomingDamage) {
        if(victim == null || attacker == null) return incomingDamage;

        if (new Random().nextDouble() < 0.30) {
            LivingEntity attackerEntity = (LivingEntity) attacker.getBukkitEntity();
            if(attackerEntity != null && attackerEntity.isValid()) {
                attackerEntity.damage(incomingDamage * 0.25);
                attackerEntity.getWorld().playSound(attackerEntity.getLocation(), Sound.ENCHANT_THORNS_HIT, 1f, 1f);
            }
        }
        return incomingDamage;
    }
}