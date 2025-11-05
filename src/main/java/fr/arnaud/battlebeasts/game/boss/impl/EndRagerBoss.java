package fr.arnaud.battlebeasts.game.boss.impl;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.game.arena.impl.BossArena;
import fr.arnaud.battlebeasts.game.boss.AbstractBossController;
import fr.arnaud.battlebeasts.utils.*;
import net.minecraft.server.v1_13_R2.BossBattle;
import net.minecraft.server.v1_13_R2.EntityInsentient;
import net.minecraft.server.v1_13_R2.EnumHand;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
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

public class EndRagerBoss extends AbstractBossController {

    private static final Random RNG = new Random();

    private int rage = 0;
    private boolean isAnnihilating = false;

    private int groundShatterCooldown = 0;
    private int teleportFlurryCooldown = 0;
    private int voidSlamCooldown = 20;

    private BukkitTask bossTask;

    @Override
    public void initialize(BossArena arena, LivingEntity bossEntity) {
        super.initialize(arena, bossEntity);

        if (arena == null || bossEntity == null || this.bossEntity == null) {
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "EndRangerBoss failed to initialize.");
            return;
        }

        arena.setBossBarColor(BossBattle.BarColor.PURPLE);
        arena.setBossHighlightColor(ChatColor.DARK_PURPLE);
    }

    @Override
    public void onStart() {

        if (arena == null || bossEntity == null) {
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "EndRagerBoss failed to start.");
            return;
        }

        bossEntity.setInvulnerable(true);
        bossEntity.setGravity(false);
        bossEntity.teleport(arena.getCenterLocation().add(0, 100, 0));

        Location center = arena.getCenterLocation();
        arena.getPlayer().playSound(arena.getPlayer().getLocation(), Sound.AMBIENT_CAVE, SoundCategory.AMBIENT, 1f, 1f);

        bossTask = new BukkitRunnable() {
            private int ticks = 0;
            final int duration = 33;
            @Override
            public void run() {
                if (ticks > duration) {
                    this.cancel();
                    return;
                }

                arena.getPlayer().playSound(arena.getPlayer().getLocation(), Sound.BLOCK_GLASS_BREAK, 2f, 1.5f);

                for (int i = 0; i < 6; i++) {
                    Vector direction = new Vector(RNG.nextDouble() - 0.5, 0, RNG.nextDouble() - 0.5)
                            .normalize();
                    double distance = RNG.nextDouble() * 15;
                    Location crackEnd = center.clone().add(direction.multiply(distance));
                    Block targetBlock = bossEntity.getWorld().getHighestBlockAt(crackEnd);
                    Material material = (ticks % 2 == 0) ? Material.BLACK_STAINED_GLASS : Material.PURPLE_STAINED_GLASS;

                    PacketUtils.sendTempBlockChange(arena, targetBlock, material, 20L);
                }
                ticks++;
            }
        }.runTaskTimer(BattleBeasts.getInstance(), 0L, 3L);

        Bukkit.getScheduler().runTaskLater(BattleBeasts.getInstance(), () -> {

            bossEntity.getWorld().playSound(center, Sound.ENTITY_WITHER_SPAWN, 2f, 1f);
            bossEntity.getWorld().playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 3f, 1f);
            ParticleUtils.createImpactSphere(center, Particle.SQUID_INK,
                    15.0, 15L, 150);

            bossEntity.teleport(center);
            bossEntity.setGravity(true);

            for (Entity mob : new ArrayList<>(arena.getPlayerMobs())) {
                if (mob == null || mob.isDead() || !mob.isValid()) continue;
                Vector knockback = mob.getLocation().toVector().subtract(center.toVector()).normalize()
                        .multiply(1.5).setY(0.5);
                mob.setVelocity(knockback);
            }

            bossEntity.setInvulnerable(false);
            arena.broadcastMessage(ChatColor.DARK_PURPLE + "An ancient rage awakens...");

            onTick();
        }, 100L);
    }

    @Override
    public void onTick() {

        if (arena == null || bossEntity == null) {
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "EndRagerBoss failed to schedule ticks.");
            return;
        }

        if (bossTask != null) bossTask.cancel();

        bossTask = Bukkit.getScheduler().runTaskTimer(BattleBeasts.getInstance(), () -> {
            if (arena == null || bossEntity == null) {
                bossTask.cancel();
                return;
            }

            ticksLived++;

            groundShatterCooldown--;
            teleportFlurryCooldown--;
            voidSlamCooldown--;

            updateRageBar();

            if (isAnnihilating && ticksLived % 40 == 0) {
                performBasicTeleportAttack();
                return;
            }

            if (ticksLived % 100 == 0) addRage(5);

            if (rage >= 75 && voidSlamCooldown <= 0) {
                performVoidSlam();
                voidSlamCooldown = 500;
            } else if (rage >= 50 && teleportFlurryCooldown <= 0) {
                performTeleportFlurry();
                teleportFlurryCooldown = 400;
            } else if (/*rage >= 25 && */groundShatterCooldown <= 0) {
                performGroundShatter();
                groundShatterCooldown = 240;
            } else if (ticksLived % 80 == 0) {
                performBasicTeleportAttack();
            }
        }, 0L, 1L);
    }

    @Override
    public void onDamageTaken(double damage) {
        if (!isAnnihilating) addRage(1);
    }

    @Override
    public void onDamageDealt(double damage) {
        if (!isAnnihilating) addRage(1);
    }

    @Override
    public void onEnd() {
        if (bossTask != null) bossTask.cancel();
    }

    @Override
    public void onDefeat() {
        if (arena == null) {
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "EndRagerBoss failed to end");
        } else {
            arena.broadcastMessage(ChatColor.GREEN + "The rage is cooling off...");
        }
        onEnd();
    }

    private void addRage(int amount) {
        if (arena == null || bossEntity == null || isAnnihilating) return;

        int oldRage = rage;
        rage = Math.min(100, rage + amount);

        AttributeInstance speed = bossEntity.getAttribute(Attribute.GENERIC_MOVEMENT_SPEED);
        AttributeInstance damage = bossEntity.getAttribute(Attribute.GENERIC_ATTACK_DAMAGE);
        if (speed == null || damage == null) return;

        if (oldRage < 25 && rage >= 25) {
            arena.broadcastMessage(ChatColor.YELLOW + "The End-Rager becomes agitated!");
            speed.setBaseValue(speed.getBaseValue() * 1.15);
            bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.ENTITY_ENDERMAN_AMBIENT, 2f, 1.5f);
        }

        if (oldRage < 50 && rage >= 50) {
            arena.broadcastMessage(ChatColor.DARK_PURPLE + "The End-Rager grows furious!");
            damage.setBaseValue(damage.getBaseValue() * 1.25);
            bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.ENTITY_ENDERMAN_SCREAM, 2f, 1.2f);
        }

        if (oldRage < 75 && rage >= 75) {
            arena.broadcastMessage(ChatColor.RED + "The End-Rager becomes unstoppable!");
            bossEntity.addPotionEffect(new PotionEffect(
                    PotionEffectType.DAMAGE_RESISTANCE, Integer.MAX_VALUE, 0, true, false));
            bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.ENTITY_WITHER_HURT, 2f, 0.8f);
        }

        if (oldRage < 100 && rage >= 100) performAnnihilation();
    }

    private void updateRageBar() {
        if (arena == null || arena.getPlayer() == null) return;
        float progress = Math.min(rage, 100);
        TitleUtils.sendActionBar(arena.getPlayer(), ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "RAGE" + " "
                + progress + "%");
    }

    private void performBasicTeleportAttack() {
        if (arena == null || bossEntity == null) return;

        LivingEntity target = TargetUtils.findFurthest(arena.getPlayerMobs(), bossEntity);
        if (target == null || target.isDead() || !target.isValid()) return;

        Location targetLoc = target.getLocation();
        Location teleportPos = targetLoc.clone().add(RNG.nextDouble() * 4 - 2, 0, RNG.nextDouble() * 4 - 2);
        teleportPos.setY(bossEntity.getWorld().getHighestBlockYAt(teleportPos));

        bossEntity.teleport(teleportPos);
        bossEntity.getWorld().playSound(teleportPos, Sound.ENTITY_ENDERMAN_TELEPORT, 1.5f, 1f);

        Bukkit.getScheduler().runTaskLater(BattleBeasts.getInstance(), () -> {
            if (bossEntity.isDead() || !bossEntity.isValid() || target.isDead() || !target.isValid()) return;

            TargetUtils.lookAt(target.getLocation(), bossEntity);
            ((EntityInsentient) ((CraftEntity) bossEntity).getHandle()).a(EnumHand.MAIN_HAND);

            if (bossEntity.getLocation().distanceSquared(target.getLocation()) < 16) {
                double damage = Objects.requireNonNull(bossEntity.getAttribute(Attribute.GENERIC_ATTACK_DAMAGE)).getValue();
                arena.dealBossDamage(target, damage);
                onDamageDealt(damage);
            }
        }, 5L);
    }

    private void performGroundShatter() {
        if (arena == null || bossEntity == null) return;

        Entity target = TargetUtils.findClosest(arena.getPlayerMobs(), bossEntity);
        if (target == null || target.isDead() || !target.isValid()) return;

        arena.broadcastMessage(ChatColor.DARK_PURPLE + "The ground TREMBLES!");
        bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.ENTITY_IRON_GOLEM_DEATH, 2f, 0.5f);

        final Location startLoc = bossEntity.getLocation();
        final Vector direction = target.getLocation().toVector().subtract(startLoc.toVector()).normalize();
        final double waveSpeed = 1.5;
        final double maxDistance = 20.0;

        new BukkitRunnable() {
            double distanceTraveled = 0;
            final List<UUID> alreadyHit = new ArrayList<>();

            @Override
            public void run() {
                if (distanceTraveled > maxDistance || bossEntity.isDead()) {
                    this.cancel();
                    return;
                }

                Location waveFront = startLoc.clone().add(direction.clone().multiply(distanceTraveled));
                Block groundBlock = bossEntity.getWorld().getHighestBlockAt(waveFront).getLocation().getBlock();

                if (groundBlock.getType() != Material.AIR) {
                    ParticleUtils.createBlockPopUpEffect(groundBlock.getType(), groundBlock.getLocation()
                            .add(0.5, -1.2, 0.5), 5L);
                }

                ParticlePacketUtils.displayParticle( waveFront.add(0, 1, 0), Particle.CRIT,
                        5, 0.5F, 0.5F, 0.5F, 0.1F);

                for (Entity mob : new ArrayList<>(arena.getPlayerMobs())) {
                    if (mob == null || mob.isDead() || !mob.isValid()) continue;
                    if (!alreadyHit.contains(mob.getUniqueId()) && isNearLine(mob.getLocation(), startLoc, direction, 0.2)
                        && mob.getLocation().distance(startLoc) <= distanceTraveled) {
                            alreadyHit.add(mob.getUniqueId());
                            arena.dealBossDamage((LivingEntity) mob, 150.0);
                            mob.setVelocity(new Vector(0, 0.8, 0).add(direction.multiply(0.5)));
                    }
                }
                distanceTraveled += waveSpeed;
            }
        }.runTaskTimer(BattleBeasts.getInstance(), 10L, 1L);
    }

    private void performTeleportFlurry() {
        if (arena == null || bossEntity == null) return;

        bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.ENTITY_ENDERMAN_SCREAM, 2f, 1.5f);
        int hitCount = (rage >= 75) ? 4 : 3;

        flurryHit(hitCount);
    }

    private void flurryHit(int hitsRemaining) {
        if (hitsRemaining <= 0 || bossEntity == null || bossEntity.isDead() || !bossEntity.isValid()) return;

        List<Entity> possibleTargets = arena.getPlayerMobs();
        if (possibleTargets.isEmpty()) return;

        Entity target = possibleTargets.get(RNG.nextInt(possibleTargets.size()));
        if (target == null || target.isDead() || !target.isValid()) return;

        bossEntity.teleport(target.getLocation().add(0, 0.1, 0));
        bossEntity.getWorld().playSound(target.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.5f, 1f);

        ((EntityInsentient) ((CraftEntity) bossEntity).getHandle()).a(EnumHand.MAIN_HAND);
        double damage = Objects.requireNonNull(bossEntity.getAttribute(Attribute.GENERIC_ATTACK_DAMAGE)).getValue();
        arena.dealBossDamage((LivingEntity) target, damage * 0.75);
        onDamageDealt(damage * 0.75);

        ParticleUtils.createStaticSphere(target.getLocation(), Particle.PORTAL, 1.5, 10L, 20);

        Bukkit.getScheduler().runTaskLater(BattleBeasts.getInstance(), () -> flurryHit(hitsRemaining - 1), 8L);
    }

    private void performVoidSlam() {
        if (arena == null || bossEntity == null) return;

        Entity target = TargetUtils.findHighestHealth(arena.getPlayerMobs());
        if (target == null || target.isDead() || !target.isValid()) return;

        Location targetLoc = target.getLocation();
        Location teleportUpLoc = targetLoc.clone().add(0, 10, 0);

        bossEntity.teleport(teleportUpLoc);
        bossEntity.getWorld().playSound(teleportUpLoc, Sound.ENTITY_ENDERMAN_TELEPORT, 2f, 1f);
        bossEntity.setInvulnerable(true);

        Bukkit.getScheduler().runTaskTimer(BattleBeasts.getInstance(), task -> {
            if (bossEntity.isDead() || !bossEntity.isValid()) {
                task.cancel();
                return;
            }

            if (bossEntity.isOnGround()) {
                bossEntity.setInvulnerable(false);
                Location landingLoc = bossEntity.getLocation();
                landingLoc.setY(arena.getPlotOrigin().getY());
                if (landingLoc.getWorld() == null) {
                    task.cancel();
                    return;
                }

                landingLoc.getWorld().playSound(landingLoc, Sound.BLOCK_ENCHANTMENT_TABLE_USE, 4f, 0.5f);
                ParticlePacketUtils.displayParticle(landingLoc, Particle.ENCHANTMENT_TABLE,
                        30, 0, 0, 0, 0);

                Bukkit.getScheduler().runTaskLater(BattleBeasts.getInstance(), () -> spawnSeismicWave(landingLoc), 20L);

                task.cancel();
            }
        }, 0L, 1L);
    }

    private void spawnSeismicWave(Location center) {
        if (arena == null || bossEntity == null || center.getWorld() == null) return;

        final double maxRadius = 10.0;
        final double damage = 50.0;
        final double knockbackStrength = 1.2;
        final double waveSpeed = 1;

        List<UUID> alreadyHit = new ArrayList<>();

        new BukkitRunnable() {
            double currentRadius = 1.0;

            @Override
            public void run() {
                if (currentRadius > maxRadius) {
                    cancel();
                    return;
                }

                ParticleUtils.createSeismicWave(center, currentRadius, Material.END_STONE);

                for (Entity mob : new ArrayList<>(arena.getPlayerMobs())) {
                    if (mob == null || !mob.isValid() || mob.isDead() || alreadyHit.contains(mob.getUniqueId())) continue;

                    double distance = mob.getLocation().distance(center);

                    if (distance >= currentRadius - waveSpeed && distance <= currentRadius + waveSpeed) {
                        alreadyHit.add(mob.getUniqueId());
                        arena.dealBossDamage((LivingEntity) mob, damage);

                        Vector knockback = mob.getLocation().toVector().subtract(center.toVector()).normalize()
                                    .multiply(0.5).setY(knockbackStrength);
                        mob.setVelocity(knockback);
                    }
                }
                currentRadius += waveSpeed;
            }
        }.runTaskTimer(BattleBeasts.getInstance(), 0L, 1L);

        center.getWorld().playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 3f, 0.8f);
        ParticlePacketUtils.displayParticle(center, Particle.ENCHANTMENT_TABLE, 30, 0, 0, 0, 0);
    }

    private void performAnnihilation() {
        if (arena == null || bossEntity == null) return;

        isAnnihilating = true;
        arena.broadcastMessage(ChatColor.DARK_RED + "" + ChatColor.BOLD + "RAGE CONSUMES ALL!");
        bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.ENTITY_WITHER_SPAWN, 3f, 0.5f);

        ParticleUtils.createImpactSphere(bossEntity.getLocation(), Particle.SQUID_INK,
                15.0, 40L, 100);

        EnvironmentUtils.setPlayerWeather(arena.getPlayer(), true);
        EnvironmentUtils.playThunderForPlayer(arena.getPlayer(), bossEntity.getLocation());

        AttributeInstance speed = bossEntity.getAttribute(Attribute.GENERIC_MOVEMENT_SPEED);
        AttributeInstance damage = bossEntity.getAttribute(Attribute.GENERIC_ATTACK_DAMAGE);
        AttributeInstance kbResist = bossEntity.getAttribute(Attribute.GENERIC_KNOCKBACK_RESISTANCE);
        if (speed == null || damage == null || kbResist == null) return;

        speed.setBaseValue(speed.getBaseValue() * 1.5);
        damage.setBaseValue(damage.getBaseValue() * 5.0);
        kbResist.setBaseValue(1.0);
    }

    private boolean isNearLine(Location point, Location lineStart, Vector lineDirection, double maxDist) {
        Vector toPoint = point.toVector().subtract(lineStart.toVector());
        Vector cross = toPoint.crossProduct(lineDirection);
        return cross.lengthSquared() < maxDist * maxDist;
    }
}
