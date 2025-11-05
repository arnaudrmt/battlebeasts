package fr.arnaud.battlebeasts.game.ability;

import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;

import java.util.List;

public interface WeaponAbility {

    default double onAttack(IBattleBeast attacker, IBattleBeast victim, double currentDamage) {
        return currentDamage;
    }

    default double onDamaged(IBattleBeast victim, IBattleBeast attacker, double incomingDamage) {
        return incomingDamage;
    }

    default boolean performActiveAbility(LivingEntity attacker, LivingEntity target) {
        return false;
    }

    default void onTick(IBattleBeast owner, List<Entity> allies, List<Entity> enemies) {}
}
