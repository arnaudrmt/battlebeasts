package fr.arnaud.battlebeasts.game.ability.archer;

import fr.arnaud.battlebeasts.game.ability.WeaponAbility;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import fr.arnaud.battlebeasts.utils.ParticlePacketUtils;
import org.bukkit.Particle;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CorrosiveTipAbility implements WeaponAbility {

    private final Map<UUID, Integer> corrosionStacks = new HashMap<>();

    @Override
    public double onAttack(IBattleBeast attacker, IBattleBeast victim, double currentDamage) {
        UUID victimId = victim.getBukkitEntity().getUniqueId();
        int stacks = Math.min(5, corrosionStacks.getOrDefault(victimId, 0) + 1);
        corrosionStacks.put(victimId, stacks);

        if (victim.getBukkitEntity().isValid()) {
            ParticlePacketUtils.displayParticle(
                    victim.getBukkitEntity().getLocation(),
                    Particle.SLIME,
                    10, 0.5F, 0.5F, 0.5F, 0.1F
            );
        }
        return currentDamage;
    }

    @Override
    public double onDamaged(IBattleBeast victim, IBattleBeast attacker, double incomingDamage) {
        int stacks = corrosionStacks.getOrDefault(victim.getBukkitEntity().getUniqueId(), 0);
        if (stacks > 0) {
            double defenseReduction = 1.0 + (stacks * 0.05);
            return incomingDamage * defenseReduction;
        }
        return incomingDamage;
    }
}