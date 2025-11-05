package fr.arnaud.battlebeasts.game.boss;

import fr.arnaud.battlebeasts.game.arena.impl.BossArena;
import org.bukkit.entity.LivingEntity;

public abstract class AbstractBossController {
    protected BossArena arena;
    protected LivingEntity bossEntity;
    protected int currentPhase;
    protected int ticksLived = 0;

    public void initialize(BossArena arena, LivingEntity bossEntity) {
        this.arena = arena;
        this.bossEntity = bossEntity;
        this.currentPhase = 1;
    }

    public abstract void onStart();

    public abstract void onTick();

    public abstract void onDamageTaken(double damage);

    public abstract void onDamageDealt(double damage);

    public abstract void onDefeat();

    public abstract void onEnd();

    protected void setPhase(int phase) {
        this.currentPhase = phase;
    }
}
