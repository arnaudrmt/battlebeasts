package fr.arnaud.battlebeasts.game.ability.berserker;

import fr.arnaud.battlebeasts.game.ability.WeaponAbility;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import org.bukkit.entity.LivingEntity;

public class RampageAbility implements WeaponAbility {

    @Override
    public double onAttack(IBattleBeast attacker, IBattleBeast victim, double currentDamage) {
        if(attacker == null || attacker.getBukkitEntity() == null) return currentDamage;

        LivingEntity entity = (LivingEntity) attacker.getBukkitEntity();
        if(!entity.isValid()) return currentDamage;

        double healthPercent = entity.getHealth() / entity.getMaxHealth();
        double damageMultiplier = 1.0 + ((1.0 - healthPercent) * 0.5);
        return currentDamage * damageMultiplier;
    }
}