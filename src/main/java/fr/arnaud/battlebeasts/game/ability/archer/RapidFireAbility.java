package fr.arnaud.battlebeasts.game.ability.archer;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.game.ability.WeaponAbility;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import fr.arnaud.battlebeasts.utils.ParticlePacketUtils;
import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.entity.LivingEntity;

import java.util.*;

public class RapidFireAbility implements WeaponAbility {

    private final Set<UUID> rapidFireActive = new HashSet<>();
    private final Map<UUID, Long> cooldownMap = new HashMap<>();
    private final long cooldownMillis;

    public RapidFireAbility(long cooldownSeconds) {
        this.cooldownMillis = cooldownSeconds * 1000L;
    }

    @Override
    public boolean performActiveAbility(LivingEntity attacker, LivingEntity target) {

        if (attacker == null || !attacker.isValid()) return false;

        UUID attackerId = attacker.getUniqueId();
        long currentTime = System.currentTimeMillis();
        if (cooldownMap.containsKey(attackerId) && currentTime - cooldownMap.get(attackerId) < cooldownMillis) return false;

        cooldownMap.put(attackerId, currentTime);
        rapidFireActive.add(attackerId);

        Bukkit.getScheduler().runTaskLater(BattleBeasts.getInstance(), () -> rapidFireActive.remove(attackerId), 60L);

        ParticlePacketUtils.displayParticle(attacker.getLocation(), Particle.CLOUD,
                20, 0.5F, 0.5F, 0.5F, 0.1F);

        return true;
    }

    @Override
    public double onAttack(IBattleBeast attacker, IBattleBeast victim, double currentDamage) {
        if (attacker == null || attacker.getBukkitEntity() == null) return currentDamage;
        if (rapidFireActive.contains(attacker.getBukkitEntity().getUniqueId())) return currentDamage * 1.25;
        return currentDamage;
    }
}