package fr.arnaud.battlebeasts.nms.v1_13_R2.ai;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.game.ability.DefaultMageAttack;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import fr.arnaud.battlebeasts.managers.player.CardManager;
import fr.arnaud.battlebeasts.managers.player.WeaponManager;
import fr.arnaud.battlebeasts.models.Stats;
import fr.arnaud.battlebeasts.models.cards.Card;
import fr.arnaud.battlebeasts.models.cards.CardTemplate;
import fr.arnaud.battlebeasts.models.items.WeaponTemplate;
import net.minecraft.server.v1_13_R2.*;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftLivingEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityTargetEvent;

import java.util.List;

public class PathfinderGoalMageSpellAttack extends PathfinderGoal {

    private final EntityInsentient mob;
    private final IBattleBeast battleBeast;

    private EntityLiving target;
    private int attackCooldown = 0;

    private final double speed;
    private final float minAttackRangeSquared;
    private final float maxAttackRangeSquared;

    private final CardManager cardManager;
    private final WeaponManager weaponManager;

    public enum MovementState { IDLE, MOVING_CLOSER, KITING_AWAY }
    private MovementState currentState = MovementState.IDLE;

    public PathfinderGoalMageSpellAttack(EntityInsentient mob, double speed, float minRange, float maxRange) {
        this.mob = mob;
        this.battleBeast = (IBattleBeast) mob;
        this.speed = speed;
        this.minAttackRangeSquared = minRange * minRange;
        this.maxAttackRangeSquared = maxRange * maxRange;

        BattleBeasts plugin = BattleBeasts.getInstance();
        this.cardManager = plugin.getCardManager();
        this.weaponManager = plugin.getWeaponManager();

        this.a(2);
    }

    @Override
    public boolean a() {

        List<Entity> potentialTargets = this.battleBeast.getEnemyTargets();
        if (potentialTargets == null || potentialTargets.isEmpty()) return false;

        double followRange = this.mob.getAttributeInstance(GenericAttributes.FOLLOW_RANGE).getValue();
        double followRangeSquared = followRange * followRange;

        EntityLiving closestTarget = null;
        double closestDistance = Double.MAX_VALUE;

        for (Entity entity : potentialTargets) {
            if (!(entity instanceof LivingEntity) || entity.isDead()) continue;

            EntityLiving nmsTarget = ((CraftLivingEntity) entity).getHandle();
            double distance = mob.h(nmsTarget);

            if (distance < closestDistance && distance <= followRangeSquared) {
                closestDistance = distance;
                closestTarget = nmsTarget;
            }
        }

        if (closestTarget != null) {
            target = closestTarget;
            return true;
        }
        return false;
    }

    @Override
    public boolean b() {
        return target != null && target.isAlive() && !mob.getNavigation().p();
    }

    @Override
    public void c() {
        if (target != null) mob.setGoalTarget(target, EntityTargetEvent.TargetReason.CUSTOM, true);
    }

    @Override
    public void d() {
        target = null;
        mob.setGoalTarget(null);
    }

    @Override
    public void e() {

        if (target == null || !target.isAlive()) return;

        attackCooldown = Math.max(0, attackCooldown - 1);
        double distanceSquared = mob.h(target);

        handleNavigation(distanceSquared);

        if (distanceSquared < minAttackRangeSquared) {
            currentState = MovementState.KITING_AWAY;
        } else if (distanceSquared > maxAttackRangeSquared) {
            currentState = MovementState.MOVING_CLOSER;
        } else {
            currentState = MovementState.IDLE;
            if (attackCooldown <= 0) {
                useAbility();
                attackCooldown = calculateAttackCooldown();
            }
        }
    }

    public MovementState getCurrentState() {
        return currentState;
    }

    private void handleNavigation(double distanceSquared) {
        if (distanceSquared < minAttackRangeSquared) {
            Vec3D away = RandomPositionGenerator.b((EntityCreature) mob, 16, 7,
                    new Vec3D(target.locX, target.locY, target.locZ));
            if (away != null) mob.getNavigation().a(away.x, away.y, away.z, speed);
        } else if (distanceSquared > maxAttackRangeSquared) {
            mob.getNavigation().a(target, speed);
        }
    }

    private void useAbility() {
        mob.getControllerLook().a(target, 30.0F, 30.0F);

        Card card = battleBeast.getCard();
        boolean used = false;

        if (card != null && card.getEquippedWeaponId() != null) {
            WeaponTemplate weapon = weaponManager.getTemplate(card.getEquippedWeaponId());
            if (weapon != null && weapon.getAbility() != null) {
                used = weapon.getAbility().performActiveAbility(
                        (LivingEntity) mob.getBukkitEntity(),
                        (LivingEntity) target.getBukkitEntity()
                );
            }
        }

        if (!used) {
            DefaultMageAttack.INSTANCE.performActiveAbility(
                    (LivingEntity) mob.getBukkitEntity(),
                    (LivingEntity) target.getBukkitEntity()
            );
        }
    }


    private int calculateAttackCooldown() {
        Card card = battleBeast.getCard();
        if (card == null) return 40;

        int level = BattleBeasts.getInstance().getLevelingManager().getLevelFromExperience(card.getExperience());
        Stats stats = getFinalStats(card, level);

        int attackSpeed = stats.getAttackSpeed();
        return attackSpeed <= 0 ? 40 : 200 / attackSpeed;
    }

    private Stats getFinalStats(Card card, int level) {
        CardTemplate template = cardManager.getTemplate(card.getTemplateId());
        if (template == null) return new Stats(0,0,0,0,0,0);

        Stats finalStats = new Stats(
                template.getBaseStats().getHealth() + level * 5,
                template.getBaseStats().getStrength() + level,
                template.getBaseStats().getDefense() + level,
                template.getBaseStats().getAttackSpeed(),
                template.getBaseStats().getCritChance(),
                template.getBaseStats().getSpeed()
        );
        finalStats.add(card.getBonusStats());

        if (card.getEquippedWeaponId() != null) {
            WeaponTemplate weapon = weaponManager.getTemplate(card.getEquippedWeaponId());
            if (weapon != null && template.getType() == weapon.getRequiredType()) {
                finalStats.add(weapon.getBonusStats());
            }
        }

        return finalStats;
    }
}
