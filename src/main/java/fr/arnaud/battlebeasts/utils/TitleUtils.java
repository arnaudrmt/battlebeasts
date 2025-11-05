package fr.arnaud.battlebeasts.utils;

import net.minecraft.server.v1_13_R2.IChatBaseComponent;
import net.minecraft.server.v1_13_R2.PacketPlayOutTitle;
import net.minecraft.server.v1_13_R2.PlayerConnection;
import org.bukkit.ChatColor;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftPlayer;
import org.bukkit.entity.Player;

/**
 * A utility class for sending Titles and Action Bar messages to players using NMS packets.
 */
public final class TitleUtils {

    /**
     * Sends a title and subtitle to a player with specific timings.
     *
     * @param player    The player to send the title to.
     * @param title     The main title text. Can be null for no title.
     * @param subtitle  The subtitle text. Can be null for no subtitle.
     * @param fadeIn    The time in ticks for the title to fade in.
     * @param stay      The time in ticks for the title to stay on screen.
     * @param fadeOut   The time in ticks for the title to fade out.
     */
    public static void sendTitle(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        if (player == null || !player.isOnline()) {
            return;
        }

        PlayerConnection connection = ((CraftPlayer) player).getHandle().playerConnection;

        PacketPlayOutTitle timesPacket = new PacketPlayOutTitle(PacketPlayOutTitle.EnumTitleAction.TIMES, null, fadeIn, stay, fadeOut);
        connection.sendPacket(timesPacket);

        if (subtitle != null) {
            String translatedSubtitle = ChatColor.translateAlternateColorCodes('&', subtitle);
            IChatBaseComponent iChatSubtitle = IChatBaseComponent.ChatSerializer.a("{\"text\":\"" + translatedSubtitle + "\"}");
            PacketPlayOutTitle subtitlePacket = new PacketPlayOutTitle(PacketPlayOutTitle.EnumTitleAction.SUBTITLE, iChatSubtitle);
            connection.sendPacket(subtitlePacket);
        }

        if (title != null) {
            String translatedTitle = ChatColor.translateAlternateColorCodes('&', title);
            IChatBaseComponent iChatTitle = IChatBaseComponent.ChatSerializer.a("{\"text\":\"" + translatedTitle + "\"}");
            PacketPlayOutTitle titlePacket = new PacketPlayOutTitle(PacketPlayOutTitle.EnumTitleAction.TITLE, iChatTitle);
            connection.sendPacket(titlePacket);
        }
    }

    /**
     * Sends a title and subtitle to a player using default timings.
     * (Defaults: 0.5s fade-in, 3.5s stay, 1s fade-out)
     *
     * @param player   The player to send the title to.
     * @param title    The main title text.
     * @param subtitle The subtitle text.
     */
    public static void sendTitle(Player player, String title, String subtitle) {
        sendTitle(player, title, subtitle, 10, 70, 20);
    }

    /**
     * Sends an Action Bar message to a player.
     *
     * @param player  The player to send the message to.
     * @param message The message to display.
     */
    public static void sendActionBar(Player player, String message) {
        if (player == null || !player.isOnline() || message == null) {
            return;
        }

        String translatedMessage = ChatColor.translateAlternateColorCodes('&', message);
        IChatBaseComponent iChatMessage = IChatBaseComponent.ChatSerializer.a("{\"text\":\"" + translatedMessage + "\"}");
        PacketPlayOutTitle actionBarPacket = new PacketPlayOutTitle(PacketPlayOutTitle.EnumTitleAction.ACTIONBAR, iChatMessage);

        ((CraftPlayer) player).getHandle().playerConnection.sendPacket(actionBarPacket);
    }

    /**
     * Clears the currently displayed title from the player's screen.
     *
     * @param player The player whose title should be cleared.
     */
    public static void clearTitle(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        PacketPlayOutTitle clearPacket = new PacketPlayOutTitle(PacketPlayOutTitle.EnumTitleAction.CLEAR, null);
        ((CraftPlayer) player).getHandle().playerConnection.sendPacket(clearPacket);
    }

    /**
     * Resets all title settings (timings, text) for the player to the client defaults.
     *
     * @param player The player whose title settings should be reset.
     */
    public static void resetTitle(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        PacketPlayOutTitle resetPacket = new PacketPlayOutTitle(PacketPlayOutTitle.EnumTitleAction.RESET, null);
        ((CraftPlayer) player).getHandle().playerConnection.sendPacket(resetPacket);
    }
}