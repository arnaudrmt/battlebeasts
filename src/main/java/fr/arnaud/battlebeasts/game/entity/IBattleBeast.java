package fr.arnaud.battlebeasts.game.entity;

import fr.arnaud.battlebeasts.models.Stats;
import fr.arnaud.battlebeasts.models.cards.Card;
import net.minecraft.server.v1_13_R2.EntityLiving;
import org.bukkit.entity.Entity;

import java.util.List;

public interface IBattleBeast {

    void applyBattleBeastsData(Card card, String displayName, Stats finalStats);

    void setEnemyTargets(List<Entity> targets);

    EntityLiving getPathfinderTarget();

    Entity getBukkitEntity();

    List<Entity> getEnemyTargets();

    void setCard(Card card);

    Card getCard();

    void setTrueMaxHealth(double health);

    double getTrueMaxHealth();

    void setTrueCurrentHealth(double health);

    double getTrueCurrentHealth();

    void updateVanillaHealthBar();
}
