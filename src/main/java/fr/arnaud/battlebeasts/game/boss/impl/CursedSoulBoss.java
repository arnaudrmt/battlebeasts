package fr.arnaud.battlebeasts.game.boss.impl;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.game.arena.impl.BossArena;
import fr.arnaud.battlebeasts.game.boss.AbstractBossController;
import fr.arnaud.battlebeasts.nms.v1_13_R2.mobs.impl.CustomVex;
import fr.arnaud.battlebeasts.utils.ParticlePacketUtils;
import fr.arnaud.battlebeasts.utils.ParticleUtils;
import fr.arnaud.battlebeasts.utils.TargetUtils;
import net.minecraft.server.v1_13_R2.BossBattle;
import net.minecraft.server.v1_13_R2.EntityCreature;
import net.minecraft.server.v1_13_R2.NavigationAbstract;
import net.minecraft.server.v1_13_R2.World;
import org.bukkit.*;
import org.bukkit.craftbukkit.v1_13_R2.CraftWorld;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.logging.Level;

public class CursedSoulBoss extends AbstractBossController {

    private static final Random RNG = new Random();

    private int soulBoltCooldown = 80;
    private int spectralPhaseCooldown = 200;
    private int mirrorImageCooldown = 500;
    private final List<LivingEntity> illusions = new ArrayList<>();

    private NavigationAbstract navigation;
    private BukkitTask bossTask;

    @Override
    public void initialize(BossArena arena, LivingEntity bossEntity) {
        super.initialize(arena, bossEntity);

        if (arena == null || bossEntity == null || this.bossEntity == null) {
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "CursedSoulBoss failed to initialize.");
            return;
        }

        this.navigation = ((EntityCreature) ((CraftEntity) this.bossEntity).getHandle()).getNavigation();

        arena.setBossBarColor(BossBattle.BarColor.PINK);
        arena.setBossHighlightColor(ChatColor.LIGHT_PURPLE);
    }

    @Override
    public void onStart() {

        if (arena == null || bossEntity == null) {
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "CursedSoulBoss failed to start.");
            return;
        }

        arena.broadcastMessage(ChatColor.LIGHT_PURPLE + "A chilling presence fills the air...");

        bossEntity.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, Integer.MAX_VALUE, 1,
                false, false));
        bossEntity.setGravity(false);

        onTick();
    }

    @Override
    public void onTick() {
        if (arena == null || bossEntity == null) {
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "CursedSoulBoss failed to schedule ticks.");
            return;
        }

        if (bossTask != null) bossTask.cancel();

        bossTask = Bukkit.getScheduler().runTaskTimer(BattleBeasts.getInstance(), () -> {
            if (arena == null || bossEntity == null) {
                bossTask.cancel();
                return;
            }

            ticksLived++;

            ParticlePacketUtils.displayParticle(bossEntity.getLocation(),Particle.CLOUD,  3,
                    0.5F, 0.5F, 0.5F, 0);

            switch (currentPhase) {
                case 1: tickPhase1(); break;
                case 2: tickPhase2(); break;
            }
        }, 0L, 1L);
    }

    @Override
    public void onEnd() {
        if (bossTask != null) bossTask.cancel();
        shatterIllusions(null);
    }

    private void tickPhase1() {
        soulBoltCooldown--;
        spectralPhaseCooldown--;

         if (soulBoltCooldown <= 0) {
            performSoulBolt();
            soulBoltCooldown = 80 + RNG.nextInt(40);
        }

        if (ticksLived % 60 == 0 && spectralPhaseCooldown <= 0 && RNG.nextBoolean()) {
            performSpectralPhase();
            spectralPhaseCooldown = 200 + RNG.nextInt(100);
        }
    }

    private void tickPhase2() {
        mirrorImageCooldown--;

        if (mirrorImageCooldown <= 0) {
            performMirrorImage();
            mirrorImageCooldown = 600;
        } else if (illusions.isEmpty() && ticksLived % 100 == 0) {
            performEtherealDash();
        }
    }

    @Override
    public void onDamageTaken(double damage) {
        if (bossEntity == null || bossEntity.isDead() || !bossEntity.isValid()) return;

        if (currentPhase == 2 && !illusions.isEmpty()) {
            shatterIllusions(bossEntity);
        }

        double healthPercent = bossEntity.getHealth() / bossEntity.getMaxHealth();

        if (currentPhase == 1 && healthPercent < 0.7) transitionToPhase2();
        else if (currentPhase == 2 && healthPercent < 0.3) transitionToPhase3();
    }

    @Override
    public void onDamageDealt(double damage) {}

    @Override
    public void onDefeat() {
        if (arena == null) {
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "CursedSoulBoss failed to end");
        } else {
            arena.broadcastMessage(ChatColor.GREEN + "The curse is lifted...");
        }
        onEnd();
    }

    private void performSoulBolt() {
        if (arena == null || bossEntity == null) return;

        LivingEntity target = TargetUtils.findClosest(arena.getPlayerMobs(), bossEntity);
        if (target == null || target.isDead() || !target.isValid()) return;

        bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.ENTITY_EVOKER_CAST_SPELL, 1.5f, 1.5f);

        Bukkit.getScheduler().runTaskLater(BattleBeasts.getInstance(), task -> {
            if (bossEntity.isDead() || target.isDead()) task.cancel();

            Location start = bossEntity.getEyeLocation();
            Location end = target.getEyeLocation();
            Vector direction = end.toVector().subtract(start.toVector()).normalize();
            double distance = start.distance(end);

            if (start.getWorld() == null) return;

            var result = start.getWorld().rayTraceEntities(start, direction, distance,
                    e -> e.getUniqueId().equals(target.getUniqueId()));

            if (result != null && result.getHitEntity() != null) {
                arena.dealBossDamage(target, 80.0);
                ParticleUtils.drawLine(start, end, Particle.CRIT_MAGIC, 0.15);
                target.getWorld().playSound(target.getLocation(), Sound.ENTITY_GENERIC_HURT, 1f, 1f);
            }
        }, 20L);
    }

    private void performSpectralPhase() {
        if (arena == null || bossEntity == null) return;

        Location startLocation = bossEntity.getLocation();
        if (startLocation.getWorld() == null) return;

        startLocation.getWorld().playSound(startLocation, Sound.ENTITY_ENDERMAN_TELEPORT, 2f, 0.5f);
        ParticlePacketUtils.displayParticle(startLocation, Particle.SMOKE_LARGE,
                30, 0.5F, 0.5F, 0.5F, 0.1F);

        bossEntity.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 60, 2,
                false, false));
        bossEntity.setInvulnerable(true);

        if (navigation != null ) navigation.q();

        Bukkit.getScheduler().runTaskLater(BattleBeasts.getInstance(), () -> {
            if (bossEntity == null || bossEntity.isDead() || !bossEntity.isValid()) return;

            Location center = arena.getCenterLocation();
            if (center.getWorld() == null) return;

            double xOffset = (RNG.nextBoolean() ? 1 : -1) * 15.0;
            double zOffset = (RNG.nextBoolean() ? 1 : -1) * 15.0;
            double y = center.getWorld().getHighestBlockYAt((int)(center.getX() + xOffset),
                    (int)(center.getZ() + zOffset)) + 5.0;

            Location reappearLocation = new Location(center.getWorld(), center.getX() + xOffset, y, center.getZ() + zOffset);
            if (reappearLocation.getWorld() == null) return;

            bossEntity.teleport(reappearLocation);
            reappearLocation.getWorld().playSound(reappearLocation, Sound.ENTITY_ENDERMAN_TELEPORT, 2f, 1.5f);
            ParticlePacketUtils.displayParticle(reappearLocation,Particle.PORTAL,
                    50, 0.5F, 0.5F, 0.5F, 0.5F);

            bossEntity.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, Integer.MAX_VALUE,
                    1, false, false));
            bossEntity.setInvulnerable(false);
        }, 40L);
    }

    private void performEtherealDash() {
        if (arena == null || bossEntity == null) return;

        Entity target = TargetUtils.findClosest(arena.getPlayerMobs(), bossEntity);
        if (target == null || target.isDead() || !target.isValid()) return;

        Location startPos = bossEntity.getLocation();
        Location targetPos = target.getLocation();

        Vector direction2D = targetPos.toVector().subtract(startPos.toVector());
        direction2D.setY(0);
        direction2D.normalize();

        double flightAltitude = target.getWorld().getHighestBlockYAt(targetPos) + 6.0;

        Location p0 = targetPos.clone();
        p0.subtract(direction2D.clone().multiply(12)).setY(flightAltitude);

        Location p2 = targetPos.clone();
        p2.add(direction2D.clone().multiply(12)).setY(flightAltitude);

        Location p1 = targetPos.clone();
        p1.setY(target.getWorld().getHighestBlockYAt(targetPos) - 3);

        int duration = 30;

        bossEntity.setInvulnerable(true);
        bossEntity.getWorld().playSound(startPos, Sound.ENTITY_ENDERMAN_TELEPORT, 2f, 2f);

        new BukkitRunnable() {
            private int ticks = 0;
            private final List<UUID> hitThisDash = new ArrayList<>();

            @Override
            public void run() {
                if (ticks > duration || bossEntity.isDead() || !bossEntity.isValid()) {
                    bossEntity.setInvulnerable(false);
                    this.cancel();
                    return;
                }

                Location currentPos = getLocation();

                bossEntity.teleport(currentPos);
                ParticlePacketUtils.displayParticle(currentPos, Particle.FLAME, 5, 0.1F, 0.1F, 0.1F, 0);

                for (Entity mob : new ArrayList<>(arena.getPlayerMobs())) {
                    if (mob == null || mob.isDead() || !mob.isValid()) continue;
                    if (!hitThisDash.contains(mob.getUniqueId()) && mob.getLocation().distanceSquared(currentPos) < 4) {
                        hitThisDash.add(mob.getUniqueId());
                        arena.dealBossDamage((LivingEntity) mob, 120.0);
                        ((LivingEntity) mob).addPotionEffect(new PotionEffect(PotionEffectType.POISON, 100, 0));
                    }
                }
                ticks++;
            }

            private Location getLocation() {
                double t = (double) ticks / duration;
                double oneMinusT = 1 - t;

                double x = (oneMinusT * oneMinusT * p0.getX()) + (2 * oneMinusT * t * p1.getX()) + (t * t * p2.getX());
                double y = (oneMinusT * oneMinusT * p0.getY()) + (2 * oneMinusT * t * p1.getY()) + (t * t * p2.getY());
                double z = (oneMinusT * oneMinusT * p0.getZ()) + (2 * oneMinusT * t * p1.getZ()) + (t * t * p2.getZ());

                return new Location(startPos.getWorld(), x, y, z);
            }
        }.runTaskTimer(BattleBeasts.getInstance(), 0L, 1L);
    }

    private void performMirrorImage() {
        if (arena == null || bossEntity == null) return;

        shatterIllusions(null);
        LivingEntity realBoss = bossEntity;

        realBoss.getWorld().playSound(realBoss.getLocation(), Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 2f, 1f);

        List<LivingEntity> vexes = new ArrayList<>();
        vexes.add(realBoss);

        World nmsWorld = ((CraftWorld) bossEntity.getWorld()).getHandle();

        for (int i = 0; i < 2; i++) {
            Location loc = arena.getRandomLocation();
            CustomVex illusionNMS = new CustomVex(nmsWorld);
            illusionNMS.setPosition(loc.getX(), loc.getY(), loc.getZ());
            nmsWorld.addEntity(illusionNMS);

            LivingEntity illusion = (LivingEntity) illusionNMS.getBukkitEntity();
            illusion.setMaxHealth(1);
            illusion.setHealth(1);

            arena.addTemporaryMob(illusion);
            illusions.add(illusion);
            vexes.add(illusion);
            illusionNMS.setEnemyTargets(arena.getPlayerMobs());
        }

        realBoss.teleport(arena.getRandomLocation());

        Bukkit.getScheduler().runTaskTimer(BattleBeasts.getInstance(), task -> {
            if (illusions.isEmpty() && !vexes.contains(realBoss)) {
                task.cancel();
                return;
            }

            for (LivingEntity vex : vexes) {
                if (vex == null || vex.isDead() || !vex.isValid()) continue;
                LivingEntity target = TargetUtils.findClosest(arena.getPlayerMobs(), bossEntity);
                if (target != null) {
                    ParticleUtils.drawLine(vex.getEyeLocation(), target.getLocation(), Particle.CRIT_MAGIC, 0.3);
                    arena.dealBossDamage(target, 20.0);
                }
            }
        }, 40L, 40L);
    }

    private void shatterIllusions(LivingEntity realBossHit) {
        for (LivingEntity illusion : illusions) {
            if (illusion != null && !illusion.isDead() && illusion.isValid() && !illusion.equals(realBossHit)) {
                ParticlePacketUtils.displayParticle(illusion.getLocation(), Particle.SMOKE_LARGE,
                        20, 0, 0, 0, 0);
                illusion.remove();
            }
        }
        illusions.clear();
    }

    private void performWellOfSouls() {
        if (arena == null || bossEntity == null) return;

        new BukkitRunnable() {
            private int timer = 0;
            private boolean isChanneling = true;
            final int vulnerableDuration = 100;
            final int channelDuration = 100;

            @Override
            public void run() {
                if (bossEntity == null || bossEntity.isDead() || !bossEntity.isValid()) {
                    this.cancel();
                    return;
                }

                if (isChanneling) {
                    if (timer == 0) {
                        bossEntity.teleport(arena.getCenterLocation().add(0, 10, 0));
                        bossEntity.setInvulnerable(true);
                        bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 2f, 0.5f);
                    }

                    double radius = (double) timer / channelDuration * 10.0;
                    ParticleUtils.createStaticRing(arena.getCenterLocation(), Particle.SQUID_INK,
                            2L, (int)(radius * 5), 10);

                    for (Entity mob : arena.getPlayerMobs()) {
                        if (mob.getLocation().distanceSquared(arena.getPlotOrigin().toLocation(mob.getWorld())) <
                                radius * radius) {
                            ((LivingEntity) mob).addPotionEffect(new PotionEffect(PotionEffectType.SLOW,
                                    20, 1));
                        }
                    }

                    if (timer >= channelDuration) {
                        if (arena.getCenterLocation().getWorld() != null)
                            arena.getCenterLocation().getWorld().playSound(arena.getCenterLocation(), Sound.ENTITY_WITHER_DEATH,
                                    2f, 1f);

                        for (Entity mob : new ArrayList<>(arena.getPlayerMobs())) {
                            if (mob == null || mob.isDead() || !mob.isValid()) continue;
                            if (mob.getLocation().distanceSquared(arena.getCenterLocation()) < 100) {
                                arena.dealBossDamage((LivingEntity) mob, 500.0);
                            }
                        }

                        ParticleUtils.createEruptingBlockPillar( arena.getCenterLocation(),
                                15.0, 10.0, 20L);

                        isChanneling = false;
                        bossEntity.teleport(arena.getCenterLocation());
                        bossEntity.setInvulnerable(false);
                        bossEntity.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, vulnerableDuration, 5));
                        timer = 0;
                    }
                } else {
                    if (timer >= vulnerableDuration) {
                        isChanneling = true;
                        timer = 0;
                    }
                }
                timer++;
            }
        }.runTaskTimer(BattleBeasts.getInstance(), 0L, 20L);
    }

    private void transitionToPhase2() {
        setPhase(2);
        ((CraftEntity) bossEntity).getHandle().noclip = false;
    }

    private void transitionToPhase3() {
        setPhase(3);
        ((CraftEntity) bossEntity).getHandle().noclip = true;
        shatterIllusions(null);
        performWellOfSouls();
    }
}
