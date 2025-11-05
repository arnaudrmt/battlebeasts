package fr.arnaud.battlebeasts.managers;

import fr.arnaud.battlebeasts.BattleBeasts;
import net.minecraft.server.v1_13_R2.ChatComponentText;
import net.minecraft.server.v1_13_R2.EnumChatFormat;
import net.minecraft.server.v1_13_R2.Packet;
import net.minecraft.server.v1_13_R2.PacketPlayOutScoreboardTeam;
import org.bukkit.ChatColor;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftPlayer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

public class PlayerScoreboardManager {

    public void setPlayerTeam(Player player, String teamName, ChatColor color, List<Entity> entities) {
        PacketPlayOutScoreboardTeam packet = createTeamPacket(teamName, color, entities);
        sendPacket(player, packet);
    }

    private PacketPlayOutScoreboardTeam createTeamPacket(String teamName, ChatColor color, List<Entity> entities) {

        PacketPlayOutScoreboardTeam packet = new PacketPlayOutScoreboardTeam();

        setField(packet, "a", teamName);
        setField(packet, "b", new ChatComponentText(teamName));
        setField(packet, "e", "always");
        setField(packet, "f", "always");
        setField(packet, "g", EnumChatFormat.valueOf(color.name()));
        setField(packet, "i", 0);
        setField(packet, "j", 1);

        List<String> entityUUIDs = new ArrayList<>();
        for (Entity entity : entities) {
            entityUUIDs.add(entity.getUniqueId().toString());
        }
        setField(packet, "h", entityUUIDs);

        return packet;
    }

    public void removePlayerTeam(Player player, String teamName) {

        PacketPlayOutScoreboardTeam packet = new PacketPlayOutScoreboardTeam();

        setField(packet, "a", teamName);
        setField(packet, "i", 1);

        sendPacket(player, packet);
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
            BattleBeasts.getInstance().getLogger().log(Level.WARNING, "Could not set field:" + fieldName, e);
        }
    }
}
