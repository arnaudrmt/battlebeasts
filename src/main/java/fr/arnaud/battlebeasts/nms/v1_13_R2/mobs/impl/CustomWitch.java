package fr.arnaud.battlebeasts.nms.v1_13_R2.mobs.impl;

import fr.arnaud.battlebeasts.nms.v1_13_R2.ai.PathfinderGoalHover;
import fr.arnaud.battlebeasts.nms.v1_13_R2.ai.PathfinderGoalMageSpellAttack;
import fr.arnaud.battlebeasts.nms.v1_13_R2.mobs.CustomBattleMob;
import net.minecraft.server.v1_13_R2.EntityTypes;
import net.minecraft.server.v1_13_R2.World;

public class CustomWitch extends CustomBattleMob {

    public CustomWitch(World world) {
        super(EntityTypes.WITCH, world);
    }

    @Override
    protected void registerBattleGoals() {
        this.goalSelector.a(2,
                new PathfinderGoalMageSpellAttack(this, 1.0D, 4.0F, 10.0F));
        this.goalSelector.a(1,
                new PathfinderGoalHover(this, 1.0D));
    }

    @Override
    public void k(float f) {}
}
