package fr.arnaud.battlebeasts.utils;

import net.minecraft.server.v1_13_R2.PacketPlayOutWorldParticles;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.craftbukkit.v1_13_R2.CraftParticle;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftPlayer;
import org.bukkit.entity.Player;

public class ParticlePacketUtils {

    private static final int RENDER_DISTANCE_SQUARED = 4096;

    public static void displayParticle(Location location, Particle particle, int count, float offsetX, float offsetY, float offsetZ, float speed) {
        if (location.getWorld() == null) return;

        PacketPlayOutWorldParticles packet = new PacketPlayOutWorldParticles(
                CraftParticle.toNMS(particle),
                true,
                (float) location.getX(),
                (float) location.getY(),
                (float) location.getZ(),
                offsetX,
                offsetY,
                offsetZ,
                speed,
                count
        );

        for (Player player : location.getWorld().getPlayers()) {
            if (player.getLocation().distanceSquared(location) < RENDER_DISTANCE_SQUARED) {
                ((CraftPlayer) player).getHandle().playerConnection.sendPacket(packet);
            }
        }
    }

    public static void displayParticle(Location location, Particle particle) {
        displayParticle(location, particle, 1, 0f, 0f, 0f, 0f);
    }
}