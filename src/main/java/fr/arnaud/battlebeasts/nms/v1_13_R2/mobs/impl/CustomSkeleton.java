package fr.arnaud.battlebeasts.nms.v1_13_R2.mobs.impl;

import fr.arnaud.battlebeasts.nms.v1_13_R2.ai.PathfinderGoalAttackNearest;
import fr.arnaud.battlebeasts.nms.v1_13_R2.mobs.CustomBattleMob;
import net.minecraft.server.v1_13_R2.*;

public class CustomSkeleton extends CustomBattleMob implements IRangedEntity {

    public CustomSkeleton(World world) {
        super(EntityTypes.SKELETON, world);
    }

    @Override
    protected void registerBattleGoals() {
        this.goalSelector.a(2, new PathfinderGoalAttackNearest(this));
    }

    @Override
    public void a(EntityLiving target, float charge) {

        if (target == null || !target.isAlive()) {
            return;
        }

        EntityTippedArrow arrow = new EntityTippedArrow(this.world, this);

        double dX = target.locX - this.locX;
        double dY = target.getBoundingBox().minY + (double)(target.length / 3.0F) - arrow.locY;
        double dZ = target.locZ - this.locZ;
        double distance = (double) MathHelper.sqrt(dX * dX + dZ * dZ);

        arrow.shoot(dX, dY + distance * 0.2D, dZ, 1.6F, 1.0F);

        this.world.addEntity(arrow);
    }

    @Override
    public void s(boolean b) {}
}
