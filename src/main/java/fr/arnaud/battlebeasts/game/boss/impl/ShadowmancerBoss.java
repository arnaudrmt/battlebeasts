package fr.arnaud.battlebeasts.game.boss.impl;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.game.arena.impl.BossArena;
import fr.arnaud.battlebeasts.game.boss.AbstractBossController;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import fr.arnaud.battlebeasts.nms.v1_13_R2.mobs.impl.CustomHusk;
import fr.arnaud.battlebeasts.nms.v1_13_R2.mobs.impl.CustomSkeleton;
import fr.arnaud.battlebeasts.nms.v1_13_R2.mobs.impl.CustomWitherSkeleton;
import fr.arnaud.battlebeasts.nms.v1_13_R2.mobs.impl.CustomZombie;
import fr.arnaud.battlebeasts.utils.*;
import net.minecraft.server.v1_13_R2.*;
import net.minecraft.server.v1_13_R2.World;
import org.bukkit.*;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.craftbukkit.v1_13_R2.CraftWorld;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftEntity;
import org.bukkit.craftbukkit.v1_13_R2.inventory.CraftItemStack;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.logging.Level;

public class ShadowmancerBoss extends AbstractBossController {

    private static final Random RNG = new Random();

    private final double hoverAltitude = 8.0;
    private double baseY;

    private int necroticBoltCooldown = 80;
    private int raiseDeadCooldown = 400;
    private int waveOfDespairCooldown = 300;
    private int soulChainsCooldown = 600;

    private BukkitTask bossTask;
    private NavigationAbstract navigation;

    @Override
    public void initialize(BossArena arena, LivingEntity bossEntity) {
        super.initialize(arena, bossEntity);

        if (arena == null || bossEntity == null || this.bossEntity == null) {
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "ShadowmancerBoss failed to initialize.");
            return;
        }

        this.navigation = ((EntityCreature) ((CraftEntity) this.bossEntity).getHandle()).getNavigation();

        ((CustomWitherSkeleton) ((CraftEntity) bossEntity).getHandle()).clearGoals();

        arena.setBossBarColor(BossBattle.BarColor.WHITE);
        arena.setBossHighlightColor(ChatColor.GRAY);
    }

    @Override
    public void onStart() {

        if (arena == null || bossEntity == null) {
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "EndRagerBoss failed to start.");
            return;
        }

        bossEntity.setInvulnerable(true);
        bossEntity.setGravity(false);
        Location center = arena.getCenterLocation();

        ParticleUtils.createStaticRing(center, Particle.SPELL_WITCH, 5.0, 200L, 50);
        if (center.getWorld() != null) center.getWorld().playSound(center, Sound.ENTITY_EVOKER_PREPARE_SUMMON, 2f, 1f);

        new BukkitRunnable() {
            final int duration = 120;
            private int ticks = 0;

            @Override
            public void run() {
                if (arena == null || bossEntity == null) {
                    cancel();
                    return;
                }

                if (ticks > duration) {
                    bossEntity.setInvulnerable(false);
                    arena.broadcastMessage(ChatColor.DARK_GRAY + "You dare challenge the master of souls?");
                    baseY = bossEntity.getLocation().getY();
                    cancel();
                    onTick();
                    return;
                }

                double y = center.getY() + (hoverAltitude * ((double) ticks / duration));
                float yaw = bossEntity.getLocation().getYaw() + 14;

                bossEntity.teleport(new Location(center.getWorld(), center.getX(), y, center.getZ(), yaw, 0));
                ParticlePacketUtils.displayParticle(bossEntity.getLocation(), Particle.SMOKE_LARGE,
                        10, 0.5F, 1, 0.5F, 0);
                ticks++;
            }
        }.runTaskTimer(BattleBeasts.getInstance(), 60L, 1L);
    }

    @Override
    public void onTick() {

        if (arena == null || bossEntity == null) {
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "ShadowmancerBoss failed to schedule ticks.");
            return;
        }

        if (bossTask != null) bossTask.cancel();

        bossTask = Bukkit.getScheduler().runTaskTimer(BattleBeasts.getInstance(), () -> {
            if (arena == null || bossEntity == null) {
                bossTask.cancel();
                return;
            }

            ticksLived++;

            ParticlePacketUtils.displayParticle(bossEntity.getLocation(), Particle.SQUID_INK,
                    1, 0.5F, 0.5F, 0.5F, 0.01F);

            if (currentPhase < 3) {
                double yOffset = Math.sin(ticksLived / 20.0) * 0.5;
                bossEntity.teleport(bossEntity.getLocation().add(0, baseY + yOffset - bossEntity.getLocation().getY(), 0));
            }

            switch (currentPhase) {
                case 1: tickPhase1(); break;
                case 2: tickPhase2(); break;
                case 3: tickPhase3(); break;
            }
        }, 0L, 1L);
    }

    @Override
    public void onDefeat() {
        if (arena == null) {
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "ShadowmancerBoss failed to end");
        } else {
            arena.broadcastMessage(ChatColor.GREEN + "...");
        }
        onEnd();
    }

    @Override
    public void onEnd() {
        if (bossTask != null) bossTask.cancel();
        if (arena == null || arena.getPlayer() == null) return;
        EnvironmentUtils.setPlayerWeather(arena.getPlayer(), false);
    }

    @Override
    public void onDamageTaken(double damage) {
        if (bossEntity == null || bossEntity.isDead() || !bossEntity.isValid()) return;

        double healthPercent = bossEntity.getHealth() / bossEntity.getMaxHealth();

        if (currentPhase == 1 && healthPercent < 0.60) transitionToPhase2();
        else if (currentPhase == 2 && healthPercent < 0.25) transitionToPhase3();
        else if (currentPhase == 3 && healthPercent < 0.05) performFinalReckoning();
    }

    @Override
    public void onDamageDealt(double damage) {}

    private void tickPhase1() {
        if (arena == null || bossEntity == null) return;

        necroticBoltCooldown--;
        raiseDeadCooldown--;
        waveOfDespairCooldown--;

        if (necroticBoltCooldown <= 0) performNecroticBolt();
        if (raiseDeadCooldown <= 0) performRaiseDead();
        if (waveOfDespairCooldown <= 0) performWaveOfDespair();
    }

    private void transitionToPhase2() {
        if (arena == null || bossEntity == null) return;

        setPhase(2);

        arena.broadcastMessage(ChatColor.DARK_GRAY + "Enough games! Feel my wrath!");
        bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.ENTITY_WITHER_AMBIENT, 3f, 0.5f);

        EnvironmentUtils.setPlayerWeather(arena.getPlayer(), true);
        EnvironmentUtils.playThunderForPlayer(arena.getPlayer(), bossEntity.getLocation());

        raiseDeadCooldown = 360;
        soulChainsCooldown = 600;
    }

    private void tickPhase2() {
        if (arena == null || bossEntity == null) return;

        raiseDeadCooldown--;
        soulChainsCooldown--;

        if (ticksLived % 60 == 0) {
            Location center = arena.getCenterLocation();
            double x = center.getX() + (RNG.nextDouble() * 20.0 - 10.0);
            double z = center.getX() + (RNG.nextDouble() * 20.0 - 10.0);

            Location newPos = new Location(bossEntity.getWorld(), x, baseY, z);
            if (newPos.getWorld() == null) return;

            bossEntity.teleport(newPos);
            newPos.getWorld().playSound(newPos, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1.5f);
        }

        if (soulChainsCooldown <= 0) performSoulChains();
        else if (raiseDeadCooldown <= 0) performLegionOfTheDamned();
        else performNecroticBolt();
    }

    private void transitionToPhase3() {
        if (arena == null || bossEntity == null) return;

        setPhase(3);

        arena.broadcastMessage(ChatColor.DARK_GRAY + "No! I will not be undone!");
        bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.ENTITY_WITHER_DEATH, 2f, 0.8f);

        EnvironmentUtils.setPlayerWeather(arena.getPlayer(), false);

        this.navigation.q();
        bossEntity.setGravity(true);
        bossEntity.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, Integer.MAX_VALUE, 0));

        necroticBoltCooldown = 80;
    }

    private void tickPhase3() {
        if (arena == null || bossEntity == null || necroticBoltCooldown == -1) return;

        performBlinkStrikeLoop();
        necroticBoltCooldown = -1;
    }

    private void performNecroticBolt() {
        if (arena == null || bossEntity == null) return;

        LivingEntity target = TargetUtils.findClosest(arena.getPlayerMobs(), bossEntity);
        if (target == null || target.isDead() || !target.isValid()) return;

        bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.ENTITY_EVOKER_PREPARE_ATTACK, 1.5f, 1.5f);
        necroticBoltCooldown = 80 + RNG.nextInt(40);

        Bukkit.getScheduler().runTaskLater(BattleBeasts.getInstance(), () -> {
            if (target.isDead() || !target.isValid()) return;

            Location start = bossEntity.getEyeLocation();
            Location end = target.getEyeLocation();

            Vector direction = end.toVector().subtract(start.toVector()).normalize();
            double distance = start.distance(end);
            if (start.getWorld() == null) return;

            RayTraceResult result = start.getWorld().rayTraceEntities(start, direction, distance,
                    e -> e.getUniqueId().equals(target.getUniqueId()));

            if (result != null && result.getHitEntity() != null) {
                arena.dealBossDamage(target, 80.0);
                ParticleUtils.drawLine(start, end, Particle.CRIT_MAGIC, 0.15);
                target.getWorld().playSound(target.getLocation(), Sound.ENTITY_GENERIC_HURT, 1f, 1f);
            }
        }, 20L);
    }

    private void performRaiseDead() {

        WorldServer nmsWorld = ((CraftWorld) bossEntity.getWorld()).getHandle();

        final String SKULL_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYTAzYjhhM2EzNjU5ZjEyN2QxMWU2Y2I3YWI3ODA3ZDAzMWZiY2QwZWJiNjU0OWU5Y2ZiNzQxMTQwYzRjZWFiNCJ9fX0=";

        for (int i = 0; i < 10; i++) {
            EntityLiving cursedMob;
            if (RNG.nextBoolean()) cursedMob = new CustomZombie(nmsWorld);
            else cursedMob = new CustomSkeleton(nmsWorld);

            spawnMinions(
                    cursedMob,
                    SKULL_TEXTURE,
                    ChatColor.DARK_GREEN + "" + ChatColor.BOLD + "UNDEAD",
                    500,
                    250,
                    20,
                    Particle.SQUID_INK,
                    5,
                    i
            );
        }
        raiseDeadCooldown = 400;
    }

    private void performWaveOfDespair() {
        if (arena == null || bossEntity == null) return;

        arena.broadcastMessage(ChatColor.DARK_GRAY + "Feel despair!");
        final double waveSpeed = 1;
        final int arenaSize = 50;

        Location startSide = arena.getCenterLocation().add(0, 0, -((double) arenaSize /2));
        startSide.setY(baseY);
        bossEntity.teleport(startSide);

        new BukkitRunnable() {
            double currentZ = startSide.getZ();
            @Override
            public void run() {
                if (arena == null || bossEntity == null) {
                    cancel();
                    return;
                }

                if (currentZ > arena.getCenterLocation().getZ() + ((double) arenaSize /2)) {
                    cancel();
                    bossEntity.teleport(bossEntity.getLocation().add(0, 0, (double) -arenaSize /2));
                    return;
                }

                bossEntity.teleport(bossEntity.getLocation().add(0, 0, 1));

                for (int x = -arenaSize/2; x < arenaSize/2; x++) {
                    org.bukkit.block.Block block = bossEntity.getWorld().getHighestBlockAt(x, (int)currentZ);
                    PacketUtils.sendTempBlockChange(arena, block, Material.SOUL_SAND, 10L);
                }

                for (Entity mob : new ArrayList<>(arena.getPlayerMobs())) {
                    if (mob == null || mob.isDead() || !mob.isValid()) continue;
                    if (Math.abs(mob.getLocation().getZ() - currentZ) < 1.0) {
                        arena.dealBossDamage((LivingEntity) mob, 150.0);
                        Vector knockback = mob.getLocation().toVector().subtract(bossEntity.getLocation().toVector())
                                .normalize().multiply(0.5).setY(0.7);
                        mob.setVelocity(knockback);
                    }
                }
                currentZ += waveSpeed;
            }
        }.runTaskTimer(BattleBeasts.getInstance(), 40L, 1L);
        waveOfDespairCooldown = 300;
    }

    private void performLegionOfTheDamned() {
        if (arena == null || bossEntity == null) return;

        arena.broadcastMessage(ChatColor.DARK_GRAY + "Arise, my servants!");
        bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.ENTITY_ZOMBIE_VILLAGER_CONVERTED, 2f, 0.8f);

        WorldServer nmsWorld = ((CraftWorld) bossEntity.getWorld()).getHandle();

        final String SKULL_TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZWZjMDEwNzk5MGQ1MmMwOTdkOWMxMGFhZTc3NTUwYTdkZDdkMzVmODYyYmNjNDMwOGVhZTFiZGY5ZGM0MDc2ZiJ9fX0=";

        for (int i = 0; i < 4; i++) {

            EntityLiving cursedMob;
            if (RNG.nextBoolean()) cursedMob = new CustomHusk(nmsWorld);
            else cursedMob = new CustomWitherSkeleton(nmsWorld);

            spawnMinions(
                    cursedMob,
                    SKULL_TEXTURE,
                    ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + " " + ChatColor.MAGIC + "UNDEAD",
                    1000.0F,
                    500,
                    30,
                    Particle.ENCHANTMENT_TABLE,
                    50,
                    i
            );
        }
        raiseDeadCooldown = 600;
    }

    public void spawnMinions(
            EntityLiving cursedMob,
            String texture,
            String customName,
            float health,
            int attackDamage,
            int movementSpeed,
            Particle particle,
            int particleAmount,
            int iteration) {

        World nmsWorld = ((CraftWorld) arena.getWorld()).getHandle();

        org.bukkit.inventory.ItemStack skullHelmet = new ItemBuilder(Material.PLAYER_HEAD, "")
                .setTexture(texture)
                .build();

        cursedMob.setCustomName(new ChatComponentText(customName));
        cursedMob.setCustomNameVisible(true);
        cursedMob.getAttributeInstance(GenericAttributes.maxHealth).setValue(health);
        cursedMob.setHealth(health);
        cursedMob.getAttributeInstance(GenericAttributes.MOVEMENT_SPEED).setValue(movementSpeed * 0.01);
        cursedMob.getAttributeInstance(GenericAttributes.ATTACK_DAMAGE).setValue(attackDamage);
        cursedMob.getAttributeInstance(GenericAttributes.FOLLOW_RANGE).setValue(128.0D);
        cursedMob.setSlot(EnumItemSlot.HEAD, CraftItemStack.asNMSCopy(skullHelmet));

        Location spawnLoc = arena.getRandomLocation();
        cursedMob.setPosition(spawnLoc.getX(), spawnLoc.getY() - 1, spawnLoc.getZ());

        List<Entity> playerMobs = arena.getPlayerMobs();
        Collections.shuffle(playerMobs);
        ((IBattleBeast) cursedMob).setEnemyTargets(playerMobs);

        cursedMob.setNoGravity(true);
        cursedMob.setInvulnerable(true);

        final double startY = arena.getCenterLocation().getY();
        final double targetY = startY + 2;

        new BukkitRunnable() {

            final int duration = 60;
            private int ticks = 0;
            final boolean spawned = false;

            @Override
            public void run() {

                final LivingEntity cursedLiving = (LivingEntity) cursedMob.getBukkitEntity();
                if (cursedLiving == null) {
                    this.cancel();
                    return;
                }

                if (ticks > duration) {
                    cursedLiving.setInvulnerable(false);
                    cursedLiving.setGravity(true);
                    this.cancel();
                    return;
                }

                if (!spawned) {
                    nmsWorld.addEntity(cursedMob);
                    arena.addTemporaryMob((LivingEntity) cursedMob.getBukkitEntity());
                }

                Location finalParticleLocation = cursedLiving.getLocation();
                if (finalParticleLocation.getWorld() == null) return;

                finalParticleLocation.setY(finalParticleLocation.getWorld()
                        .getHighestBlockYAt(finalParticleLocation));

                arena.getWorld().spawnParticle(Particle.BLOCK_CRACK, finalParticleLocation,
                        10, 0.3, 0.1, 0.3, Material.DIRT.createBlockData());

                ParticlePacketUtils.displayParticle(cursedLiving.getLocation(), particle,
                        particleAmount, 0.5F, 1, 0.5F, 0);

                double progress = (double)  ticks / duration;
                double newY = startY + (progress * (targetY - startY));

                cursedLiving.teleport(new Location(cursedLiving.getWorld(), cursedLiving.getLocation().getX(), newY,
                        cursedLiving.getLocation().getZ()));
                ticks++;
            }
        }.runTaskTimer(BattleBeasts.getInstance(), iteration * 10L, 1L);
    }

    private void performSoulChains() {
        if (arena == null || bossEntity == null) return;

        arena.broadcastMessage(ChatColor.DARK_GRAY + "Your souls are MINE!");
        bossEntity.teleport(arena.getCenterLocation().add(0, hoverAltitude, 0));
        bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.BLOCK_CONDUIT_ACTIVATE, 2f, 0.5f);

        final int duration = 100;

        new BukkitRunnable() {
            private int ticks = 0;
            @Override
            public void run() {
                if (ticks > duration || bossEntity.isDead()) {
                    bossEntity.setInvulnerable(false);
                    arena.getPlayerMobs().forEach(mob ->
                            ((LivingEntity) mob).removePotionEffect(PotionEffectType.SLOW));
                    this.cancel();
                    return;
                }

                for (Entity mob : arena.getPlayerMobs()) {
                    if (mob == null || mob.isDead() || !mob.isValid()) continue;
                    ParticleUtils.drawLine(bossEntity.getEyeLocation(), mob.getLocation().add(0, 1, 0),
                            Particle.CRIT_MAGIC, 0.4);

                    ((LivingEntity) mob).addPotionEffect(new PotionEffect(PotionEffectType.SLOW,
                            20, 4, false, false));

                    Vector pull = bossEntity.getLocation().toVector().subtract(mob.getLocation().toVector()).normalize()
                            .multiply(0.1);
                    mob.setVelocity(mob.getVelocity().add(pull));

                    if (ticks % 20 == 0) {
                        arena.dealBossDamage((LivingEntity) mob, 250.0);
                    }
                }
                ticks++;
            }
        }.runTaskTimer(BattleBeasts.getInstance(), 0L, 1L);
        soulChainsCooldown = 600;
    }

    private void performBlinkStrikeLoop() {
        if (arena == null || bossEntity == null) return;

        Bukkit.getScheduler().runTaskTimer(BattleBeasts.getInstance(), task -> {
            if (bossEntity == null || bossEntity.isDead() || !bossEntity.isValid() || currentPhase != 3) {
                task.cancel();
                return;
            }

            LivingEntity target = TargetUtils.findClosest(arena.getPlayerMobs(), bossEntity);
            if (target == null || target.isDead() || !target.isValid()) {
                task.cancel();
                return;
            }

            Vector behind = target.getLocation().getDirection().normalize().multiply(-2);
            Location blinkLocation = target.getLocation().clone().add(behind);
            blinkLocation.setY(target.getWorld().getHighestBlockYAt(blinkLocation));
            if (blinkLocation.getWorld() == null) return;

            bossEntity.teleport(blinkLocation);
            blinkLocation.getWorld().playSound(blinkLocation, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1.5f);

            Bukkit.getScheduler().runTaskLater(BattleBeasts.getInstance(), () -> {
                if (bossEntity.isDead() || bossEntity.isDead() || !bossEntity.isValid()) return;

                TargetUtils.lookAt(target.getLocation(), bossEntity);
                ((EntityInsentient) ((CraftEntity) bossEntity).getHandle()).a(EnumHand.MAIN_HAND);

                Location escapeLocation = arena.getRandomLocation();
                if (escapeLocation.getWorld() == null) return;

                bossEntity.teleport(escapeLocation);
                escapeLocation.getWorld().playSound(escapeLocation, Sound.ENTITY_ENDERMAN_TELEPORT,
                        1f, 1.2f);
            }, 10L);
        }, 60L, 80L);
    }

    private void performFinalReckoning() {
        if (arena == null || bossEntity == null) return;
        if (bossTask != null) bossTask.cancel();

        bossEntity.setAI(false);
        bossEntity.setInvulnerable(true);

        arena.broadcastMessage(ChatColor.RED + "The Shadowmancer gathers the last of its power for a final spell!");
        bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.BLOCK_CONDUIT_DEACTIVATE, 2f, 0.5f);

        final int channelDuration = 100;

        new BukkitRunnable() {
            private int ticks = 0;

            @Override
            public void run() {
                if (bossEntity == null || bossEntity.isDead() || !bossEntity.isValid()) {
                    this.cancel();
                    return;
                }

                if (ticks >= channelDuration) {
                    arena.broadcastMessage(ChatColor.GREEN + "The souls are consumed!");
                    ParticlePacketUtils.displayParticle(bossEntity.getLocation(), Particle.EXPLOSION_HUGE,
                            5, 0, 0, 0, 0);
                    bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.ENTITY_WITHER_DEATH, 2f, 1f);

                    for (Entity mob : new ArrayList<>(arena.getPlayerMobs())) {
                        if (mob == null || mob.isDead() || !mob.isValid()) return;
                        arena.dealBossDamage((LivingEntity) mob, 999999);
                    }
                    cancel();
                    return;
                }

                double radius = (double) ticks / channelDuration * 12.0;
                ParticleUtils.createStaticSphere(bossEntity.getLocation(), Particle.SPELL_WITCH, radius,
                        2L, (int)radius * 10);
                ticks++;
            }
        }.runTaskTimer(BattleBeasts.getInstance(), 20L, 1L);
    }
}
