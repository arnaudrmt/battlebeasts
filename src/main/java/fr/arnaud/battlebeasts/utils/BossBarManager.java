package fr.arnaud.battlebeasts.utils;

import fr.arnaud.battlebeasts.BattleBeasts;
import net.minecraft.server.v1_13_R2.BossBattle;
import net.minecraft.server.v1_13_R2.ChatComponentText;
import net.minecraft.server.v1_13_R2.Packet;
import net.minecraft.server.v1_13_R2.PacketPlayOutBoss;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftPlayer;
import org.bukkit.entity.Player;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public class BossBarManager {

    private final Map<UUID, UUID> activeBossBars = new HashMap<>();

    public void setBossBar(Player player, String title, float progress, BossBattle.BarColor color,
                           BossBattle.BarStyle style) {

        if (!hasBossBar(player)) {

            UUID bossBarUUID = UUID.randomUUID();

            PacketPlayOutBoss packet = new PacketPlayOutBoss();
            setField(packet, "a", bossBarUUID);
            setField(packet, "b", PacketPlayOutBoss.Action.ADD);
            setField(packet, "c", new ChatComponentText(title));
            setField(packet, "d", progress);
            setField(packet, "e", color);
            setField(packet, "f", style);
            activeBossBars.put(player.getUniqueId(), bossBarUUID);

            sendPacket(player, packet);
        } else {

            UUID bossBarUUID = activeBossBars.get(player.getUniqueId());

            PacketPlayOutBoss packet = new PacketPlayOutBoss();
            setField(packet, "a", bossBarUUID);
            setField(packet, "b", PacketPlayOutBoss.Action.UPDATE_PCT);
            setField(packet, "d", progress);
            setField(packet, "e", color);

            sendPacket(player, packet);
        }
    }

    public void removeBossBar(Player player) {

        if (!hasBossBar(player)) return;

        UUID bossBarUUID = activeBossBars.remove(player.getUniqueId());
        if (bossBarUUID != null) {
            PacketPlayOutBoss packet = new PacketPlayOutBoss();
            setField(packet, "a", bossBarUUID);
            setField(packet, "b", PacketPlayOutBoss.Action.REMOVE);
            sendPacket(player, packet);
        }
    }

    public boolean hasBossBar(Player player) {
        return activeBossBars.containsKey(player.getUniqueId());
    }

    public void sendPacket(Player player, Packet<?> packet) {
        ((CraftPlayer) player).getHandle().playerConnection.sendPacket(packet);
    }

    private void setField(Object object, String fieldName, Object value) {
        try {
            Field field = object.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(object, value);
        } catch (Exception e) {
            BattleBeasts.getInstance().getLogger().log(Level.WARNING, "Could not find field: " + fieldName, e);
        }
    }
}
