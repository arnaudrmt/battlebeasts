package fr.arnaud.battlebeasts.nms.v1_13_R2.mobs.impl;

import fr.arnaud.battlebeasts.nms.v1_13_R2.ai.PathfinderGoalAttackNearest;
import fr.arnaud.battlebeasts.nms.v1_13_R2.mobs.CustomBattleMob;
import net.minecraft.server.v1_13_R2.EntityTypes;
import net.minecraft.server.v1_13_R2.World;

public class CustomStray extends CustomBattleMob {

    public CustomStray(World world) {
        super(EntityTypes.STRAY, world);
    }

    @Override
    protected void registerBattleGoals() {
        this.goalSelector.a(2, new PathfinderGoalAttackNearest(this));
    }
}
