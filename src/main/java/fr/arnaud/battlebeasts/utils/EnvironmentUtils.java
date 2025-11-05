package fr.arnaud.battlebeasts.utils;

import net.minecraft.server.v1_13_R2.*;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftPlayer;
import org.bukkit.entity.Player;

public class EnvironmentUtils {

    public static void setPlayerWeather(Player player, boolean startRain) {
        int gameState = startRain ? 2 : 1;
        PacketPlayOutGameStateChange rainPacket = new PacketPlayOutGameStateChange(gameState, 0);
        sendPacket(player, rainPacket);
    }

    public static void playThunderForPlayer(Player player, Location location) {
        SoundEffect thunderSound = SoundEffects.ENTITY_LIGHTNING_BOLT_THUNDER;

        PacketPlayOutNamedSoundEffect soundPacket = new PacketPlayOutNamedSoundEffect(
                thunderSound,
                net.minecraft.server.v1_13_R2.SoundCategory.WEATHER,
                location.getX(),
                location.getY(),
                location.getZ(),
                2.0f,
                1.0f
        );

        sendPacket(player, soundPacket);
    }

    public static void setPlayerTime(Player player, long time) {
        PacketPlayOutUpdateTime timePacket = new PacketPlayOutUpdateTime(
                player.getWorld().getFullTime(),
                time,
                player.getWorld().getGameRuleValue("doDaylightCycle").equalsIgnoreCase("true")
        );
        sendPacket(player, timePacket);
    }

    private static void sendPacket(Player player, Packet<?> packet) {
        ((CraftPlayer) player).getHandle().playerConnection.sendPacket(packet);
    }
}
