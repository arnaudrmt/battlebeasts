package fr.arnaud.battlebeasts.game.ability;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.game.arena.AbstractArena;
import fr.arnaud.battlebeasts.utils.ParticleUtils;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;

public class DefaultMageAttack implements WeaponAbility {

    public static final DefaultMageAttack INSTANCE = new DefaultMageAttack();

    @Override
    public boolean performActiveAbility(LivingEntity attacker, LivingEntity target) {

        if (attacker == null || target == null || !attacker.isValid() || !target.isValid()) return false;

        Location attackerEye = attacker.getEyeLocation();
        Location targetEye = target.getEyeLocation();

        Vector direction = targetEye.toVector().subtract(attackerEye.toVector()).normalize();
        double distance = attackerEye.distance(targetEye);

        var hitResult = attacker.getWorld().rayTraceEntities(
                attackerEye,
                direction,
                distance,
                0.5,
                entity -> entity.getUniqueId().equals(target.getUniqueId())
        );

        if (hitResult == null || hitResult.getHitEntity() == null) return false;

        AbstractArena arena = BattleBeasts.getInstance().getArenaManager().getArenaByEntity(attacker.getUniqueId());

        if (arena != null ) {
            arena.onDamageInArena(attacker, target);
        }

        ParticleUtils.createMagicBolt(attackerEye, targetEye, Particle.SPELL_WITCH, Particle.ENCHANTMENT_TABLE, 30);

        return true;
    }
}
