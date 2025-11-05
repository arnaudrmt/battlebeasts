package fr.arnaud.battlebeasts.nms.v1_13_R2.ai;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.models.cards.Card;
import fr.arnaud.battlebeasts.nms.v1_13_R2.mobs.CustomBattleMob;
import fr.arnaud.battlebeasts.utils.CombatUtils;
import fr.arnaud.battlebeasts.utils.ParticleUtils;
import net.minecraft.server.v1_13_R2.*;
import org.bukkit.Particle;
import org.bukkit.util.Vector;

import java.lang.reflect.Field;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public class PathfinderGoalHover extends PathfinderGoal {

    private final EntityInsentient mob;
    private final double hoverHeight;

    private PathfinderGoalMageSpellAttack attackGoal;

    private static final double VERTICAL_AMPLITUDE = 0.05;
    private static final double HORIZONTAL_AMPLITUDE_X = 0.01;
    private static final double HORIZONTAL_AMPLITUDE_Z = 0.01;
    private static final double ANTI_GRAVITY = 0.04;
    private static final double DAMPEN_XZ = 0.8;
    private static final double DAMPEN_Y = 0.6;

    public PathfinderGoalHover(EntityInsentient mob, double hoverHeight) {
        this.mob = mob;
        this.hoverHeight = hoverHeight;

        startHoverParticles();
        this.a(1);
    }

    private void startHoverParticles() {
        CompletableFuture.runAsync(() -> {
            if (mob.getBukkitEntity() == null || !mob.getBukkitEntity().isValid()) return;
            ParticleUtils.createContinuousHoverEffect(mob.getBukkitEntity(), Particle.ENCHANTMENT_TABLE, Particle.SPELL_WITCH,
                    0.8);
        });
    }

    @Override
    public boolean a() {

        if (this.attackGoal == null) {
            this.attackGoal = findAttackGoal();
        }
        return this.attackGoal != null;
    }

    private PathfinderGoalMageSpellAttack findAttackGoal() {
        try {
            Field bField = PathfinderGoalSelector.class.getDeclaredField("b");
            bField.setAccessible(true);
            Set<?> goalItems = (Set<?>) bField.get(this.mob.goalSelector);

            for (Object goalItem : goalItems) {
                Field aField = goalItem.getClass().getDeclaredField("a");
                aField.setAccessible(true);
                PathfinderGoal goal = (PathfinderGoal) aField.get(goalItem);

                if (goal instanceof PathfinderGoalMageSpellAttack) {
                    return (PathfinderGoalMageSpellAttack) goal;
                }
            }
        } catch (Exception e) {
            BattleBeasts.getInstance().getLogger().log(Level.WARNING, "Could not find attack goal for hover AI", e);
        }
        return null;
    }

    @Override
    public void e() {

        double verticalSine = Math.sin(mob.ticksLived / 10.0) * VERTICAL_AMPLITUDE;
        double horizontalSineX = Math.sin(mob.ticksLived / 12.0) * HORIZONTAL_AMPLITUDE_X;
        double horizontalSineZ = Math.cos(mob.ticksLived / 14.0) * HORIZONTAL_AMPLITUDE_Z;

        BlockPosition currentPos = new BlockPosition(mob.locX, mob.locY, mob.locZ);
        double groundY = mob.world.getHighestBlockYAt(HeightMap.Type.MOTION_BLOCKING, currentPos).getY();
        double desiredY = groundY + hoverHeight;
        double heightDifference = desiredY - mob.locY;

        Vector navigationForce = new Vector(0, 0, 0);
        PathfinderGoalMageSpellAttack.MovementState state = attackGoal.getCurrentState();
        EntityLiving target = mob.getGoalTarget();

        if (target != null) {
            double dX = target.locX - mob.locX;
            double dZ = target.locZ - mob.locZ;
            float targetYaw = (float) (MathHelper.c(dZ, dX) * (180.0 / Math.PI)) - 90.0F;
            mob.yaw = g(mob.yaw, targetYaw, 30.0F);

            if (state != PathfinderGoalMageSpellAttack.MovementState.IDLE) {
                Vector direction = target.getBukkitEntity().getLocation().toVector()
                        .subtract(mob.getBukkitEntity().getLocation().toVector()).normalize();

                if (state == PathfinderGoalMageSpellAttack.MovementState.MOVING_CLOSER) {
                    navigationForce = direction;
                } else if (state == PathfinderGoalMageSpellAttack.MovementState.KITING_AWAY) {
                    navigationForce = direction.multiply(-1);
                }
            }
        }

        double mobSpeed = 0.1;
        Card card = ((CustomBattleMob) mob).getCard();
        if (card != null) {
            mobSpeed = CombatUtils.calculateLiveStats(card).getSpeed() * 0.02;
        }

        mob.motX += horizontalSineX + (navigationForce.getX() * mobSpeed);
        mob.motY += verticalSine + (heightDifference * 0.1) + ANTI_GRAVITY;
        mob.motZ += horizontalSineZ + (navigationForce.getZ() * mobSpeed);

        mob.motX *= DAMPEN_XZ;
        mob.motY *= DAMPEN_Y;
        mob.motZ *= DAMPEN_XZ;

        mob.velocityChanged = true;
    }

    private float g(float currentYaw, float targetYaw, float speed) {
        float f = MathHelper.g(targetYaw - currentYaw);
        if (f > speed) {
            f = speed;
        }
        if (f < -speed) {
            f = -speed;
        }
        return currentYaw + f;
    }
}
