package fr.arnaud.battlebeasts.game.ability.support;

import fr.arnaud.battlebeasts.game.ability.WeaponAbility;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import fr.arnaud.battlebeasts.utils.ParticlePacketUtils;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;

import java.util.List;

public class HealingAuraAbility implements WeaponAbility {

    private int tickCounter = 0;

    @Override
    public void onTick(IBattleBeast owner, List<Entity> allies, List<Entity> enemies) {
        tickCounter++;
        if (tickCounter < 100) return;
        tickCounter = 0;

        if(allies == null || allies.isEmpty()) return;

        LivingEntity targetToHeal = null;
        double lowestHealthPercent = 1.0;

        for (Entity ally : allies) {
            if (!(ally instanceof LivingEntity) || !ally.isValid()) continue;

            LivingEntity livingAlly = (LivingEntity) ally;
            double healthPercent = livingAlly.getHealth() / livingAlly.getMaxHealth();
            if (healthPercent < lowestHealthPercent) {
                lowestHealthPercent = healthPercent;
                targetToHeal = livingAlly;
            }
        }

        if (targetToHeal != null && targetToHeal.isValid()) {
            targetToHeal.setHealth(Math.min(targetToHeal.getMaxHealth(), targetToHeal.getHealth() + 25));
            ParticlePacketUtils.displayParticle(targetToHeal.getLocation().add(0, 1, 0), Particle.HEART,
                    5, 0.5F, 0.5F, 0.5F, 0);
        }
    }
}