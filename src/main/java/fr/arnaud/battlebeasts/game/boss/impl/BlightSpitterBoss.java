package fr.arnaud.battlebeasts.game.boss.impl;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.game.arena.impl.BossArena;
import fr.arnaud.battlebeasts.game.boss.AbstractBossController;
import fr.arnaud.battlebeasts.nms.v1_13_R2.mobs.impl.CustomCaveSpider;
import fr.arnaud.battlebeasts.utils.*;
import net.minecraft.server.v1_13_R2.*;
import net.minecraft.server.v1_13_R2.World;
import org.bukkit.*;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.v1_13_R2.CraftWorld;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftArmorStand;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Snowball;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.logging.Level;

public class BlightSpitterBoss extends AbstractBossController {

    private LivingEntity visualGiant;
    private final List<Location> acidPuddles = new ArrayList<>();
    private final List<LivingEntity> corrosionStacks = new ArrayList<>();

    private BukkitTask bossTask;
    private NavigationAbstract navigation;

    private int acidGlobCooldown = 160;

    @Override
    public void initialize(BossArena arena, LivingEntity bossEntity) {
        super.initialize(arena, bossEntity);

        if (arena == null || bossEntity == null || this.bossEntity == null) {
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "BlightSPitterBoss failed to initialize.");
            return;
        }

        this.navigation = ((EntityCreature) ((CraftEntity) this.bossEntity).getHandle()).getNavigation();

        arena.setBossBarColor(BossBattle.BarColor.GREEN);
        arena.setBossHighlightColor(ChatColor.DARK_GREEN);
    }

    @Override
    public void onStart() {

        if (arena == null || bossEntity == null) {
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "BlightSpitterBoss failed to start.");
            return;
        }

        visualGiant = (LivingEntity) bossEntity.getWorld().spawnEntity(bossEntity.getLocation(), EntityType.GIANT);
        visualGiant.setAI(false);
        visualGiant.setInvulnerable(false);
        visualGiant.setSilent(true);

        bossEntity.addPassenger(visualGiant);

        arena.broadcastMessage(ChatColor.DARK_GREEN + "A sickening presence oozes into the arena...");
        arena.getBossMobs().add(visualGiant);

        onTick();
    }

    @Override
    public void onTick() {
        if (arena == null || bossEntity == null) {
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "BlightSpitterBoss failed to schedule ticks.");
            return;
        }

        if (bossTask != null) bossTask.cancel();

        bossTask = Bukkit.getScheduler().runTaskTimer(BattleBeasts.getInstance(), () -> {
            if (arena == null || bossEntity == null) {
                bossTask.cancel();
                return;
            }

            ticksLived++;

            handleBlightTrail();
            handleAcidPuddles();
            if (currentPhase == 3) handleBlightstorm();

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
            BattleBeasts.getInstance().getLogger().log(Level.SEVERE, "BlightSpitterBoss failed to end");
        } else {
            arena.broadcastMessage(ChatColor.GREEN + "The sickening presence dissipates...");
        }
        onEnd();
    }

    @Override
    public void onEnd() {
        if (arena != null && arena.getPlayer() != null) EnvironmentUtils.setPlayerWeather(arena.getPlayer(), false);
        if (bossTask != null) bossTask.cancel();
    }

    private void tickPhase1() {
        acidGlobCooldown--;

        Entity target = TargetUtils.findHighestHealth(arena.getPlayerMobs());

        if (target != null && navigation != null) navigation.a(((CraftEntity) target).getHandle(), 1.0D);

        if (acidGlobCooldown <= 0) {
            performAcidGlob();
            acidGlobCooldown = 160;
        }
    }

    private void tickPhase2() {
        acidGlobCooldown--;

        Entity target = TargetUtils.findHighestHealth(arena.getPlayerMobs());

        if (target != null && navigation != null) navigation.a(((CraftEntity) target).getHandle(), 1.0D);

        if (acidGlobCooldown <= 0) {
            performAcidGlob();
            acidGlobCooldown = 100;
        }
    }

    private void tickPhase3() {
        Entity target = TargetUtils.findHighestHealth(arena.getPlayerMobs());

        if (target != null && navigation != null) navigation.a(((CraftEntity) target).getHandle(), 1.4D);
    }

    @Override
    public void onDamageTaken(double damage) {
        if (bossEntity == null) return;

        if (visualGiant != null) CombatUtils.sendHurtAnimation(visualGiant);

        double healthPercent = bossEntity.getHealth() / bossEntity.getMaxHealth();

        if (currentPhase == 1 && healthPercent < 0.65) transitionToPhase2();
        else if (currentPhase == 2 && healthPercent < 0.25) transitionToPhase3();
    }

    @Override
    public void onDamageDealt(double damage) {}

    private void handleBlightTrail() {
        if (ticksLived % 5 != 0 || bossEntity == null) return;

        Location finalBossLocation = bossEntity.getLocation();
        if (finalBossLocation.getWorld() == null) return;

        finalBossLocation.setY(finalBossLocation.getWorld().getHighestBlockYAt(finalBossLocation) - 1);
        Block blockBelow = finalBossLocation.getBlock();

        if (!blockBelow.getType().equals(Material.AIR)) {
            PacketUtils.sendTempBlockChange(arena, blockBelow, Material.MYCELIUM, 100L);
        }
    }

    private void handleAcidPuddles() {

        if (ticksLived % 200 == 0) {
            acidPuddles.clear();
            for (int i = 0; i < 10; i++) acidPuddles.add(arena.getRandomLocation());
        }

        if (ticksLived % 20 == 0) {
            for (Location puddleCenter : new ArrayList<>(acidPuddles)) {
                if (puddleCenter == null) continue;
                ParticlePacketUtils.displayParticle(puddleCenter, Particle.SLIME,
                        50, 1.5F, 0.2F, 1.5F, 0);
                for (Entity mob : new ArrayList<>(arena.getPlayerMobs())) {
                    if (mob.getLocation().distanceSquared(puddleCenter) < 9) {
                        arena.dealBossDamage((LivingEntity) mob, 25.0);
                    }
                }
            }
        }
    }

    private void performAcidGlob() {
        if (arena == null || bossEntity == null) return;

        LivingEntity target = TargetUtils.findClosest(arena.getPlayerMobs(), bossEntity);
        if (target == null) return;

        bossEntity.getWorld().playSound(bossEntity.getLocation(), Sound.ENTITY_LLAMA_SPIT, 2f, 0.3f);

        Location startLoc = bossEntity.getEyeLocation();
        Location targetLoc = target.getEyeLocation();

        Vector direction = targetLoc.toVector().subtract(startLoc.toVector());
        Vector velocity = direction.normalize().multiply(1.5);

        Snowball glob = bossEntity.getWorld().spawn(startLoc, Snowball.class);
        glob.setShooter(bossEntity);
        glob.setVelocity(velocity);

        glob.setMetadata("acid_glob", new FixedMetadataValue(BattleBeasts.getInstance(), true));

        BattleBeasts.getInstance().getServer().getScheduler().runTaskTimer(BattleBeasts.getInstance(), task -> {
            if (glob.isDead() || !glob.isValid()) {
                task.cancel();
                return;
            }
            ParticlePacketUtils.displayParticle(glob.getLocation(), Particle.SLIME, 1, 0, 0, 0, 0);
        }, 0L, 10L);
    }

    private void transitionToPhase2() {
        setPhase(2);
        performIncubation();
    }

    private void transitionToPhase3() {
        setPhase(3);
        if (arena != null) arena.broadcastMessage(ChatColor.DARK_GREEN + "The Blightstorm consumes the arena!");
        if (arena != null && arena.getPlayer() != null) EnvironmentUtils.setPlayerWeather(arena.getPlayer(), true);
    }

    private void handleBlightstorm() {
        if (ticksLived % 40 == 0) {
            for (Location puddleCenter : new ArrayList<>(acidPuddles)) {
                double xOffset = (new Random().nextDouble() * 4.0) - 2.0;
                double zOffset = (new Random().nextDouble() * 4.0) - 2.0;
                acidPuddles.add(puddleCenter.clone().add(xOffset, 0, zOffset));
            }
        }

        if (ticksLived % 20 == 0) {
            if (arena.getCenterLocation().getWorld() != null)
                ParticlePacketUtils.displayParticle(
                        arena.getCenterLocation(), Particle.CRIT, 200, 15, 0.5F, 15, 0);

            if (arena == null) return;

            for (Entity mob : new ArrayList<>(arena.getPlayerMobs())) {
                arena.dealBossDamage((LivingEntity) mob, 5.0);
            }
        }
    }

    private void performIncubation() {
        if (arena == null || bossEntity == null || navigation == null) return;

        navigation.q();
        bossEntity.setInvulnerable(true);

        arena.broadcastMessage(ChatColor.DARK_GREEN + "The Matriarch retreats to spin her brood!");

        World nmsWorld = ((CraftWorld) bossEntity.getWorld()).getHandle();

        new BukkitRunnable() {
            final int duration = 60;
            int ticks = 0;

            @Override
            public void run() {
                if (ticks > duration) {
                    cancel();
                    return;
                }

                double radius = 3.0 - (3.0 * ((double) ticks / duration));

                ParticleUtils.createStaticSphere(bossEntity.getLocation().add(0, 1, 0), Particle.SNOWBALL,
                        radius, 1, 50);
                ticks++;
            }
        }.runTaskTimer(BattleBeasts.getInstance(), 0L, 10L);

        for (int i = 0; i < 3; i++) {

            Location loc = arena.getRandomLocation();

            ItemStack headItem = new ItemBuilder(Material.PLAYER_HEAD, "")
                    .setTexture("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMTY2MTcxMzEyNTBlNTc4MzMzYTQ0MWZkZjRhNWI4YzYyMTYzNjQwYTlkMDZjZDY3ZGI4OTAzMWQwM2FjY2Y2In19fQ==")
                    .build();

            EntityArmorStand corrosionSack = new EntityArmorStand(nmsWorld);
            corrosionSack.setPosition(loc.getX(), loc.getY(), loc.getZ());
            corrosionSack.setCustomName(new ChatComponentText(ChatColor.DARK_GREEN + "" + ChatColor.BOLD + "EGG SAC"));
            corrosionSack.setCustomNameVisible(true);
            corrosionSack.getAttributeInstance(GenericAttributes.maxHealth).setValue(1.0);
            corrosionSack.setHealth(1.0f);

            nmsWorld.addEntity(corrosionSack);

            CraftArmorStand corrosionEntity = (CraftArmorStand) corrosionSack.getBukkitEntity();
            corrosionEntity.setVisible(false);
            corrosionEntity.setMarker(false);
            corrosionEntity.setGravity(false);
            corrosionEntity.setBasePlate(false);
            corrosionEntity.setHelmet(headItem);

            arena.addTemporaryMob(corrosionEntity);
            corrosionStacks.add(corrosionEntity);
        }

        Bukkit.getScheduler().runTaskLater(BattleBeasts.getInstance(), () -> {
            for (LivingEntity sac : new ArrayList<>(corrosionStacks)) {
                if (sac == null || !sac.isValid() || sac.isDead()) continue;

                for (int i = 0; i < 3; i++) {
                    CustomCaveSpider minion = new CustomCaveSpider(nmsWorld);
                    minion.setPosition(sac.getLocation().getX(), sac.getLocation().getY(), sac.getLocation().getZ());
                    minion.getAttributeInstance(GenericAttributes.maxHealth).setValue(50.0);
                    minion.setHealth(50.0f);
                    minion.getAttributeInstance(GenericAttributes.ATTACK_DAMAGE).setValue(5.0);
                    minion.getAttributeInstance(GenericAttributes.FOLLOW_RANGE).setValue(128.0);

                    nmsWorld.addEntity(minion);
                    arena.addTemporaryMob((LivingEntity) minion.getBukkitEntity());

                    ArrayList<Entity> shuffledMobList = new ArrayList<>(arena.getPlayerMobs());
                    Collections.shuffle(shuffledMobList);
                    minion.setEnemyTargets(shuffledMobList);
                }
                sac.remove();
            }
            corrosionStacks.clear();
            bossEntity.setInvulnerable(false);
        }, 100L);
    }
}
