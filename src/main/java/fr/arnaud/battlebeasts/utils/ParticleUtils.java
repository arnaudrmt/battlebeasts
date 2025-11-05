package fr.arnaud.battlebeasts.utils;

import fr.arnaud.battlebeasts.BattleBeasts;
import net.minecraft.server.v1_13_R2.*;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.v1_13_R2.CraftWorld;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftPlayer;
import org.bukkit.craftbukkit.v1_13_R2.inventory.CraftItemStack;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.Random;

public class ParticleUtils {

    public static void drawLine(Location start, Location end, Particle particle, double step) {
        if (start.getWorld() == null || !start.getWorld().equals(end.getWorld())) return;

        Vector direction = end.toVector().subtract(start.toVector());
        double distance = direction.length();
        direction.normalize();

        for (double d = 0; d < distance; d += step) {
            Location point = start.clone().add(direction.clone().multiply(d));
            ParticlePacketUtils.displayParticle(point, particle);
        }
    }

    public static void createImpactSphere(Location center, Particle particle, double maxRadius,
                                          long durationTicks, int particlesPerTick) {
        new BukkitRunnable() {
            private long ticksElapsed = 0;

            @Override
            public void run() {
                if (ticksElapsed > durationTicks) {
                    this.cancel();
                    return;
                }

                double currentRadius = (double) ticksElapsed / durationTicks * maxRadius;

                for (int i = 0; i < particlesPerTick; i++) {
                    double theta = 2 * Math.PI * Math.random();
                    double phi = Math.acos(2 * Math.random() - 1);

                    double x = currentRadius * Math.sin(phi) * Math.cos(theta);
                    double y = currentRadius * Math.sin(phi) * Math.sin(theta);
                    double z = currentRadius * Math.cos(phi);

                    ParticlePacketUtils.displayParticle(center.clone().add(x, y, z), particle);
                }
                ticksElapsed++;
            }
        }.runTaskTimer(BattleBeasts.getInstance(), 0L, 1L);
    }

    public static void createStaticRing(Location center, Particle particle, double radius,
                                        long durationTicks, int density) {
        new BukkitRunnable() {
            private long ticksElapsed = 0;
            private double rotation = 0;

            @Override
            public void run() {
                if (ticksElapsed > durationTicks) {
                    this.cancel();
                    return;
                }

                for (int i = 0; i < density; i++) {
                    double angle = (2 * Math.PI * i / density) + rotation;
                    double x = radius * Math.cos(angle);
                    double z = radius * Math.sin(angle);

                    ParticlePacketUtils.displayParticle(center.clone().add(x, 0, z), particle);
                }

                rotation += 0.1;
                ticksElapsed++;
            }
        }.runTaskTimer(BattleBeasts.getInstance(), 0L, 1L);
    }

    public static void createSeismicWave(Location center, double currentRadius, Material blockType) {
        final int pointsOnEdge = 32;
        for (int i = 0; i < pointsOnEdge; i++) {
            double angle = 2 * Math.PI * i / pointsOnEdge;
            double x = currentRadius * Math.cos(angle);
            double z = currentRadius * Math.sin(angle);
            Location rippleLoc = center.clone().add(x, 0, z);
            if (rippleLoc.getWorld() == null) return;

            Block groundBlock = rippleLoc.getWorld().getHighestBlockAt(rippleLoc).getLocation()
                    .subtract(0, 1, 0).getBlock();

            if (blockType == null) {
                blockType = groundBlock.getType();
            }

            if (groundBlock.getType() != Material.AIR) {
                PacketUtils.sendBlockRipplePacket(groundBlock.getLocation(), blockType.createBlockData());
            }
            ParticlePacketUtils.displayParticle(rippleLoc, Particle.SMOKE_LARGE, 1, 0f, 0f, 0f, 0.1f);
        }
    }

    public static void createStaticSphere(Location center, Particle particle, double radius, long durationTicks, int particlesPerTick) {
        new BukkitRunnable() {
            private long ticksElapsed = 0;

            @Override
            public void run() {
                if (ticksElapsed > durationTicks) {
                    this.cancel();
                    return;
                }

                for (int i = 0; i < particlesPerTick; i++) {
                    double theta = 2 * Math.PI * Math.random();
                    double phi = Math.acos(2 * Math.random() - 1);

                    double x = radius * Math.sin(phi) * Math.cos(theta);
                    double y = radius * Math.cos(phi);
                    double z = radius * Math.sin(phi) * Math.sin(theta);

                    ParticlePacketUtils.displayParticle(center.clone().add(x, y, z), particle);
                }

                ticksElapsed++;
            }
        }.runTaskTimer(BattleBeasts.getInstance(), 0L, 1L);
    }

    public static void createMagicBolt(Location start, Location end, Particle mainParticle, Particle trailParticle, double speed) {
        if (start.getWorld() == null || !start.getWorld().equals(end.getWorld())) return;

        Vector direction = end.toVector().subtract(start.toVector()).normalize();
        double distance = start.distance(end);
        long travelTicks = (long) (distance / (speed / 20.0));

        new BukkitRunnable() {
            private long ticksElapsed = 0;

            @Override
            public void run() {
                if (ticksElapsed > travelTicks) {
                    this.cancel();
                    return;
                }

                double currentDistance = (double) ticksElapsed / travelTicks * distance;
                Location orbLocation = start.clone().add(direction.clone().multiply(currentDistance));

                ParticlePacketUtils.displayParticle(orbLocation, mainParticle, 30, 0f, 0f, 0f, 0f);

                for (int i = 0; i < 3; i++) {
                    Location trailLoc = orbLocation.clone().subtract(direction.clone().multiply(i * 0.2));
                    ParticlePacketUtils.displayParticle(trailLoc, trailParticle, 30, 0f, 0f, 0f, 0.01f);
                }

                ticksElapsed++;
            }
        }.runTaskTimer(BattleBeasts.getInstance(), 0L, 1L);
    }

    public static void createContinuousHoverEffect(Entity entity, Particle mainParticle, Particle secondaryParticle, double radius) {
        new BukkitRunnable() {
            private double rotation = 0;

            @Override
            public void run() {
                if (entity == null || !entity.isValid() || entity.isDead()) {
                    this.cancel();
                    return;
                }

                Location center = entity.getLocation();

                final int ringDensity = 12;
                for (int i = 0; i < ringDensity; i++) {
                    double angle = (2 * Math.PI * i / ringDensity) + rotation;
                    double x = radius * Math.cos(angle);
                    double z = radius * Math.sin(angle);
                    ParticlePacketUtils.displayParticle(center.clone().add(x, 0.1, z), mainParticle);
                }

                if (new Random().nextInt(5) == 0) {
                    double x = (new Random().nextDouble() - 0.5) * radius * 2;
                    double z = (new Random().nextDouble() - 0.5) * radius * 2;
                    ParticlePacketUtils.displayParticle(center.clone().add(x, 0.2, z), secondaryParticle, 1, 0f, 0.1f, 0f, 0.05f);
                }

                rotation += 0.15;
            }
        }.runTaskTimer(BattleBeasts.getInstance(), 0L, 2L);
    }

    public static void createEruptingBlockPillar(Location center, double height, double radius, long durationTicks) {
        new BukkitRunnable() {
            private long ticksElapsed = 0;

            @Override
            public void run() {
                if (ticksElapsed > durationTicks) {
                    this.cancel();
                    return;
                }

                double currentHeight = (double) ticksElapsed / durationTicks * height;

                int pointsInRing = 20;
                for (int i = 0; i < pointsInRing; i++) {
                    double angle = 2 * Math.PI * i / pointsInRing;
                    double x = radius * Math.cos(angle);
                    double z = radius * Math.sin(angle);
                    Location effectLocation = center.clone().add(x, currentHeight, z);
                    if (center.getWorld() == null) return;

                    Block groundBlock = center.getWorld().getHighestBlockAt(effectLocation).getLocation().subtract(0, 1, 0).getBlock();

                    if (groundBlock.getType().isBlock() && groundBlock.getType().isSolid()) {
                        createBlockPopUpEffect(groundBlock.getType(), effectLocation, 5L);
                    }
                }
                ticksElapsed++;
            }
        }.runTaskTimer(BattleBeasts.getInstance(), 0L, 1L);
    }

    public static void createBlockPopUpEffect(Material material, Location spawnLocation, long durationTicks) {
        ArmorStand stand = spawnLocation.getWorld().spawn(spawnLocation, ArmorStand.class, (as) -> {
            as.setMarker(false);
            as.setVisible(false);
            as.setGravity(false);
            as.setSmall(true);
            as.setInvulnerable(true);
        });
        stand.getEquipment().setHelmet(new org.bukkit.inventory.ItemStack(material));
        Bukkit.getScheduler().runTaskLater(BattleBeasts.getInstance(), ()-> {
            if (stand.isValid()) {
                stand.remove();
            }
        }, durationTicks);
    }

    public static void createBlockPopUpEffect(List<Player> viewers, Material material, Location spawnLocation, long durationTicks) {

        if (spawnLocation.getWorld() == null) return;
        WorldServer nmsWorld = ((CraftWorld) spawnLocation.getWorld()).getHandle();

        EntityArmorStand nmsArmorStand = new EntityArmorStand(nmsWorld, spawnLocation.getX(), spawnLocation.getY(), spawnLocation.getZ());
        nmsArmorStand.setInvisible(true);
        nmsArmorStand.setSmall(true);
        nmsArmorStand.setNoGravity(true);
        nmsArmorStand.setInvulnerable(true);

        int entityId = nmsArmorStand.getId();

        PacketPlayOutSpawnEntityLiving spawnPacket = new PacketPlayOutSpawnEntityLiving(nmsArmorStand);

        net.minecraft.server.v1_13_R2.ItemStack nmsStack = CraftItemStack.asNMSCopy(new org.bukkit.inventory.ItemStack(material));
        PacketPlayOutEntityEquipment equipmentPacket = new PacketPlayOutEntityEquipment(entityId, EnumItemSlot.HEAD, nmsStack);

        for (Player player : viewers) {
            if (player == null || !player.isOnline()) return;
            PlayerConnection connection = ((CraftPlayer) player).getHandle().playerConnection;
            connection.sendPacket(spawnPacket);
            connection.sendPacket(equipmentPacket);
        }

        Bukkit.getScheduler().runTaskLaterAsynchronously(BattleBeasts.getInstance(), () -> {
            PacketPlayOutEntityDestroy destroyPacket = new PacketPlayOutEntityDestroy(entityId);
            for (Player player : viewers) {
                if (player != null && player.isOnline()) {
                    ((CraftPlayer) player).getHandle().playerConnection.sendPacket(destroyPacket);
                }
            }
        }, durationTicks);
    }
}