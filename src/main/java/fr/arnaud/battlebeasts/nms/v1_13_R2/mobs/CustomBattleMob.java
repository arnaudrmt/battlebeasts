package fr.arnaud.battlebeasts.nms.v1_13_R2.mobs;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import fr.arnaud.battlebeasts.models.Stats;
import fr.arnaud.battlebeasts.models.cards.Card;
import net.minecraft.server.v1_13_R2.*;
import org.bukkit.ChatColor;
import org.bukkit.entity.Entity;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;

public abstract class CustomBattleMob extends EntityMonster implements IBattleBeast {

    private double trueMaxHealth = 20.0;
    private double trueCurrentHealth = 20.0;
    private static final double VANILLA_HEALTH_SCALE = 1000.0;

    protected List<Entity> enemyTargets = null;
    protected Card card = null;

    public CustomBattleMob(EntityTypes<? extends EntityMonster> entityTypes, World world) {
        super(entityTypes, world);
    }

    @Override
    public void setCard(Card card) {
        this.card = card;
    }

    @Override
    public Card getCard() {
        return card;
    }

    @Override
    public void setEnemyTargets(List<Entity> targets) {
        this.enemyTargets = targets;
    }

    @Override
    public List<Entity> getEnemyTargets() {
        return enemyTargets;
    }

    @Override
    public void setTrueMaxHealth(double health) {
        this.trueMaxHealth = health;
    }

    @Override
    public double getTrueMaxHealth() {
        return this.trueMaxHealth;
    }

    @Override
    public void setTrueCurrentHealth(double health) {
        this.trueCurrentHealth = Math.max(0, health);
        updateVanillaHealthBar();
    }

    @Override
    public double getTrueCurrentHealth() {
        return this.trueCurrentHealth;
    }

    @Override
    public void updateVanillaHealthBar() {
        double healthPercent = this.trueCurrentHealth / this.trueMaxHealth;

        float vanillaHealth = (float) (healthPercent * VANILLA_HEALTH_SCALE);

        this.setHealth(vanillaHealth);
    }

    @Override
    public EntityLiving getPathfinderTarget() {
        return this.getGoalTarget();
    }

    @Override
    public void applyBattleBeastsData(Card card, String displayName, Stats finalStats) {

        String name = (card != null ? (ChatColor.GRAY + "[Lvl " +
                        BattleBeasts.getInstance().getLevelingManager().getLevelFromExperience(card.getExperience())
                        + "] ") : "") + displayName;

        this.setCustomName(new ChatComponentText(name));
        this.setCustomNameVisible(true);

        setTrueMaxHealth(finalStats.getHealth());
        setTrueCurrentHealth(finalStats.getHealth());

        this.getAttributeInstance(GenericAttributes.maxHealth).setValue(VANILLA_HEALTH_SCALE);
        this.setHealth((float)VANILLA_HEALTH_SCALE);

        this.getAttributeInstance(GenericAttributes.MOVEMENT_SPEED).setValue(finalStats.getSpeed() * 0.03);
        this.getAttributeInstance(GenericAttributes.ATTACK_DAMAGE).setValue(finalStats.getStrength());

        AttributeInstance followRange = getAttributeInstance(GenericAttributes.FOLLOW_RANGE);
        if (followRange != null) {
            followRange.setValue(128.0D);
        }
    }

    @Override
    protected void n() {

        clearGoals();

        this.goalSelector.a(0, new PathfinderGoalFloat(this));

        registerBattleGoals();
    }

    protected abstract void registerBattleGoals();

    public void clearGoals() {
        try {

            Field bField = PathfinderGoalSelector.class.getDeclaredField("b");
            bField.setAccessible(true);
            Field cField = PathfinderGoalSelector.class.getDeclaredField("c");
            cField.setAccessible(true);

            ((Set<?>) bField.get(this.goalSelector)).clear();
            ((Set<?>) cField.get(this.goalSelector)).clear();
            ((Set<?>) bField.get(this.targetSelector)).clear();
            ((Set<?>) cField.get(this.targetSelector)).clear();
        } catch (NoSuchFieldException | IllegalAccessException e) {
            BattleBeasts.getInstance().getLogger().log(Level.WARNING, "Could not clear mob goals.", e);
        }
    }

    @Override
    protected SoundEffect D() {
        return null;
    }

    @Override
    protected SoundEffect cs() {
        return null;
    }

    @Override
    protected SoundEffect d(DamageSource damageSource) {
        return null;
    }
}
