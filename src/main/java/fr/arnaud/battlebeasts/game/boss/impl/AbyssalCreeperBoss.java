package fr.arnaud.battlebeasts.game.boss.impl;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.game.arena.impl.BossArena;
import fr.arnaud.battlebeasts.game.boss.AbstractBossController;
import fr.arnaud.battlebeasts.nms.v1_13_R2.mobs.impl.CustomSilverfish;
import fr.arnaud.battlebeasts.utils.EnvironmentUtils;
import fr.arnaud.battlebeasts.utils.ParticlePacketUtils;
import fr.arnaud.battlebeasts.utils.ParticleUtils;
import fr.arnaud.battlebeasts.utils.TargetUtils;
import net.minecraft.server.v1_13_R2.*;
import net.minecraft.server.v1_13_R2.World;
import org.bukkit.*;
import org.bukkit.Particle;
import org.bukkit.craftbukkit.v1_13_R2.CraftWorld;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Random;
import java.util.logging.Level;

public class AbyssalCreeperBoss extends AbstractBossController {

    private static final Random RNG = new Random();

    private int voidBurstCooldown = 30;
    private int minionRuptureCooldown = 300;
    private int witherSkullCooldown = 120;
    private int voidRiftCooldown = 10;

    private NavigationAbstract navigation;
    private final double flightAltitude = 5.0;

    private BukkitTask bossTask;

    @Override
    public void initialize(BossArena arena, LivingEntity bossEntity) {
        super.initialize(arena, bossEntity);

        if (arena == null || bossEntity == null || this.bossEntity == null) {
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "AbyssalCreeperBoss failed to initialize.");
            return;
        }

        this.navigation = ((EntityCreature) ((CraftEntity) this.bossEntity).getHandle()).getNavigation();

        arena.setBossBarColor(BossBattle.BarColor.PURPLE);
        arena.setBossHighlightColor(ChatColor.DARK_PURPLE);
    }

    @Override
    public void onStart() {
        arena.broadcastMessage(ChatColor.DARK_PURPLE + "A tear in reality opens...");
        bossEntity.setGlowing(true);
        onTick();
    }

    @Override
    public void onTick() {

        if (arena == null || bossEntity == null) {
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "AbyssalCreeperBoss failed to schedule ticks");
            return;
        }

        if (bossTask != null) bossTask.cancel();

        bossTask = Bukkit.getScheduler().runTaskTimer(BattleBeasts.getInstance(), () -> {
            if (arena == null || bossEntity == null) {
                bossTask.cancel();
                return;
            }

            ticksLived++;

            if(navigation == null) return;

            if (currentPhase == 1) {
                voidBurstCooldown--;
                minionRuptureCooldown--;
                voidRiftCooldown--;

                Entity target = TargetUtils.findClosest(arena.getPlayerMobs(), bossEntity);
                if (target == null) return;

                CraftEntity craftEntity = (CraftEntity) target;
                net.minecraft.server.v1_13_R2.Entity nmsTarget = craftEntity.getHandle();

                navigation.a(nmsTarget, 1.0D);

                if (bossEntity.getLocation().distanceSquared(target.getLocation()) < 9 && voidBurstCooldown <= 0) {
                    performVoidBurst();
                    voidBurstCooldown = 80;
                }

                if (minionRuptureCooldown <= 0) {
                    performMinionRupture();
                    minionRuptureCooldown = 300 + new Random().nextInt(100);
                }

                if (voidRiftCooldown <= 0) {
                    performVoidRift();
                    voidRiftCooldown = 10 + new Random().nextInt(40);
                }
            }

            if (currentPhase == 2) {
                witherSkullCooldown--;
                minionRuptureCooldown--;

                navigation.q();

                EnvironmentUtils.setPlayerTime(arena.getPlayer(), 18000L * RNG.nextInt(100));

                Location currentLoc = bossEntity.getLocation();
                Location targetLoc = new Location(currentLoc.getWorld(), arena.getPlotOrigin().getX(),
                        arena.getPlotOrigin().getY() + flightAltitude, arena.getPlotOrigin().getZ());

                if (currentLoc.getY() < targetLoc.getY()) bossEntity.setVelocity(new Vector(0, 0.1, 0));
                else bossEntity.setVelocity(new Vector(0, 0, 0));

                ParticlePacketUtils.displayParticle(bossEntity.getLocation().add(0, 0.5, 0), Particle.PORTAL,
                        5, 0.5F, 0.5F, 0.5F, 0.1F);

                if (witherSkullCooldown <= 0) {
                    performWitherSkullAttack();
                    witherSkullCooldown = 120 + new Random().nextInt(40);
                }

                if (minionRuptureCooldown <= 0) {
                    performMinionRupture();
                    minionRuptureCooldown = 200 + new Random().nextInt(100);
                }
            }
        }, 0L, 1L);
    }

    @Override
    public void onDamageTaken(double damage) {
        if (bossEntity == null || bossEntity.isDead() || !bossEntity.isValid()) return;

        double healthPercent = bossEntity.getHealth() / bossEntity.getMaxHealth();

        if (currentPhase == 1 && healthPercent <= 0.5) {
            setPhase(2);
            arena.broadcastMessage(ChatColor.DARK_PURPLE + "The Maw collapses!");

            bossEntity.teleport(new Location(bossEntity.getWorld(), arena.getPlotOrigin().getX(),
                    arena.getPlotOrigin().getY() + 1, arena.getPlotOrigin().getZ()));

            if (navigation != null) navigation.q();
            bossEntity.setGravity(false);
            bossEntity.setInvulnerable(true);

            bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 2f, 0.5f);
            ParticlePacketUtils.displayParticle(bossEntity.getLocation(), Particle.EXPLOSION_HUGE,
                    1, 0, 0, 0, 0);

            bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 2.0f, 1.0f);

            EnvironmentUtils.setPlayerWeather(arena.getPlayer(), true);
            EnvironmentUtils.playThunderForPlayer(arena.getPlayer(), bossEntity.getLocation());

            BattleBeasts.getInstance().getServer().getScheduler().runTaskLater(BattleBeasts.getInstance(), () ->
                bossEntity.setInvulnerable(false), 40L);
        }
    }

    @Override
    public void onDamageDealt(double damage) {}

    @Override
    public void onDefeat() {
        if (arena == null) {
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "AbyssalCreeperBoss failed to end");
        } else {
            arena.broadcastMessage(ChatColor.DARK_PURPLE + "The Abyssal energy dissipates...");
        }
        onEnd();
    }

    @Override
    public void onEnd() {
        if (bossTask != null) bossTask.cancel();
    }

    private void performVoidRift() {

        if (arena == null || arena.getPlayer() == null) {
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "AbyssalCreeperBoss failed operation");
            return;
        }

        Location center = arena.getPlotOrigin().toLocation(arena.getPlayer().getWorld());
        if (center.getWorld() == null) return;

        double x = center.getX() + (new Random().nextDouble() * 20.0 - 10.0);
        double z = center.getZ() + (new Random().nextDouble() * 20.0 - 10.0);
        double y = center.getWorld().getHighestBlockYAt((int)x, (int)z);
        Location riftLoc = new Location(center.getWorld(), x, y, z);

        if (riftLoc.getWorld() == null) return;

        ParticleUtils.createStaticRing(riftLoc.clone().add(0, 0.2, 0), Particle.PORTAL,
                2.0, 40L, 20);

        BattleBeasts.getInstance().getServer().getScheduler().runTaskLater(BattleBeasts.getInstance(), () -> {

            riftLoc.getWorld().playSound(riftLoc, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 0.5f);
            ParticlePacketUtils.displayParticle(riftLoc, Particle.EXPLOSION_LARGE, 1, 0, 0, 0, 0);

            for (Entity mob : new ArrayList<>(arena.getPlayerMobs())) {
                if (mob != null && mob.isValid() && mob.getLocation().distanceSquared(riftLoc) < 4) {
                    arena.dealBossDamage((LivingEntity) mob, 80.0);
                }
            }
        }, 40L);
    }

    private void performVoidBurst() {
        if (bossEntity == null || arena == null) return;

        bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 1f, 1.5f);
        ParticlePacketUtils.displayParticle(bossEntity.getLocation().add(0, 1, 0), Particle.EXPLOSION_LARGE,
                5, 0, 0, 0, 0);

        for (Entity mob : new ArrayList<>(arena.getAllMobs())) {
            if (mob != null && !mob.isDead() && mob.isValid() && mob.getLocation().distanceSquared(bossEntity.getLocation()) < 16) {
                arena.dealBossDamage((LivingEntity) mob, 60.0);
                ((LivingEntity) mob).addPotionEffect(new PotionEffect(PotionEffectType.SLOW, 60, 1));
            }
        }
    }

    private void performMinionRupture() {
        if (bossEntity == null || arena == null) return;

        BattleBeasts.getInstance().getServer().getScheduler().runTaskLater(BattleBeasts.getInstance(), () -> {
            if (bossEntity.isDead() || !bossEntity.isValid()) return;

            bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.ENTITY_SLIME_SQUISH, 2f, 1f);

            World nmsWorld = ((CraftWorld) bossEntity.getWorld()).getHandle();

            for (int i = 0; i < 3; i++) {

                CustomSilverfish minion = new CustomSilverfish(nmsWorld);

                minion.setPosition(bossEntity.getLocation().getX(), bossEntity.getLocation().getY(), bossEntity.getLocation().getZ());

                minion.getAttributeInstance(GenericAttributes.maxHealth).setValue(50.0);
                minion.setHealth(50.0f);
                minion.getAttributeInstance(GenericAttributes.ATTACK_DAMAGE).setValue(5.0);
                minion.getAttributeInstance(GenericAttributes.FOLLOW_RANGE).setValue(128.0);

                nmsWorld.addEntity(minion);

                arena.addTemporaryMob((LivingEntity) minion.getBukkitEntity());

                minion.setEnemyTargets(arena.getPlayerMobs());
            }
        }, 30L);
    }

    private void performWitherSkullAttack() {
        if (arena == null || bossEntity == null) return;

        LivingEntity target = TargetUtils.findClosest(arena.getPlayerMobs(), bossEntity);
        if (target == null || target.isDead() || !target.isValid()) return;

        bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.ENTITY_WITHER_SHOOT, 2f, 1f);

        arena.dealBossDamage(target, 120.0);
        ParticleUtils.drawLine(bossEntity.getEyeLocation(), target.getLocation(), Particle.SQUID_INK, 0.2);
    }
}
