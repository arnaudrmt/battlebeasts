package fr.arnaud.battlebeasts.nms.v1_13_R2.ai;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import fr.arnaud.battlebeasts.models.Stats;
import fr.arnaud.battlebeasts.models.cards.Card;
import fr.arnaud.battlebeasts.models.cards.CardTemplate;
import fr.arnaud.battlebeasts.utils.TargetUtils;
import net.minecraft.server.v1_13_R2.EntityInsentient;
import net.minecraft.server.v1_13_R2.EntityLiving;
import net.minecraft.server.v1_13_R2.EnumHand;
import net.minecraft.server.v1_13_R2.PathfinderGoal;
import org.bukkit.event.entity.EntityTargetEvent;

public class PathfinderGoalAttackNearest extends PathfinderGoal {

    private final EntityInsentient mob;
    private final IBattleBeast battleBeast;
    private EntityLiving target;

    private int attackCooldown = 0;
    private int retargetCooldown = 0;

    private static final double ATTACK_RANGE = 25.0D;
    private static final int RETARGET_INTERVAL = 40;
    private static final double NAVIGATION_SPEED = 1.0D;

    public PathfinderGoalAttackNearest(EntityInsentient mob) {
        if (!(mob instanceof IBattleBeast)) {
            throw new IllegalArgumentException("PathfinderGoalAttackNearest requires IBattleBeast entity.");
        }
        this.mob = mob;
        this.battleBeast = (IBattleBeast) mob;
        this.a(5);
    }


    @Override
    public boolean a() {

        EntityLiving closest = TargetUtils.findClosest(battleBeast.getEnemyTargets(), mob);

        if (closest != null) {
            this.target = closest;
            return true;
        }
        return false;
    }

    @Override
    public boolean b() {
        return target != null && target.isAlive();
    }

    @Override
    public void c() {
        if (target != null) {
            mob.setGoalTarget(target, EntityTargetEvent.TargetReason.CUSTOM, true);
            mob.getNavigation().a(target, NAVIGATION_SPEED);
        }
    }

    @Override
    public void d() {
        target = null;
        mob.setGoalTarget(null);
        mob.getNavigation().q();
    }

    @Override
    public void e() {

        if (target == null || !target.isAlive()) return;

        attackCooldown = Math.max(0, attackCooldown - 1);
        navigateToTarget();

        if (attackCooldown <= 0 && mob.h(target) <= ATTACK_RANGE) {
            performAttack();
            attackCooldown = calculateAttackCooldown();
        }

        handleRetargeting();
    }

    private void navigateToTarget() {
        mob.getNavigation().a(target, NAVIGATION_SPEED);
    }

    private void performAttack() {
        mob.a(EnumHand.MAIN_HAND);
        mob.B(target);
    }

    private void handleRetargeting() {
        retargetCooldown--;
        if (retargetCooldown > 0) return;

        retargetCooldown = RETARGET_INTERVAL;
        EntityLiving newTarget = TargetUtils.findClosest(battleBeast.getEnemyTargets(), mob);
        if (newTarget != null && !newTarget.equals(target)) {
            target = newTarget;
            mob.setGoalTarget(target, EntityTargetEvent.TargetReason.CUSTOM, true);
        }
    }

    private int calculateAttackCooldown() {
        Card card = battleBeast.getCard();
        if (card == null) return 20;

        CardTemplate template = BattleBeasts.getInstance()
                .getCardManager().getTemplate(card.getTemplateId());
        if (template == null) return 20;

        Stats stats = template.getBaseStats();
        int attackSpeed = stats.getAttackSpeed();
        return attackSpeed > 0 ? 200 / attackSpeed : 20;
    }
}
