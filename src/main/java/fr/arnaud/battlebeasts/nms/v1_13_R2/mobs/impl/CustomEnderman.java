package fr.arnaud.battlebeasts.nms.v1_13_R2.mobs.impl;

import fr.arnaud.battlebeasts.nms.v1_13_R2.ai.PathfinderGoalAttackNearest;
import fr.arnaud.battlebeasts.nms.v1_13_R2.mobs.CustomBattleMob;
import net.minecraft.server.v1_13_R2.EntityTypes;
import net.minecraft.server.v1_13_R2.World;
import org.bukkit.event.EventHandler;

public class CustomEnderman  extends CustomBattleMob {

    public CustomEnderman(World world) {
        super(EntityTypes.ENDERMAN, world);
    }

    @Override
    protected void registerBattleGoals() {
        this.goalSelector.a(2, new PathfinderGoalAttackNearest(this));
    }

    @EventHandler
    protected boolean dz() {
        return false;
    }
}
