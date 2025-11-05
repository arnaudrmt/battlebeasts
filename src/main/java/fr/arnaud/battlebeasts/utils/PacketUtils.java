package fr.arnaud.battlebeasts.utils;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.game.arena.AbstractArena;
import net.minecraft.server.v1_13_R2.*;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.craftbukkit.v1_13_R2.CraftWorld;
import org.bukkit.craftbukkit.v1_13_R2.block.data.CraftBlockData;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftPlayer;
import org.bukkit.entity.Player;

import java.lang.reflect.Field;
import java.util.List;
import java.util.logging.Level;

public class PacketUtils {

    public static void sendTempBlockChange(AbstractArena arena, Block block, Material newMaterial, long durationTicks) {
        if (arena == null) return;
        List<Player> players = arena.getPlayers();
        if (players.isEmpty()) return;

        BlockPosition blockPos = new BlockPosition(block.getX(), block.getY(), block.getZ());

        IBlockData newBlockData = ((CraftBlockData) newMaterial.createBlockData()).getState();
        PacketPlayOutBlockChange changePacket = new PacketPlayOutBlockChange();

        changePacket.block = newBlockData;
        setPacketPosition(changePacket, blockPos);

        IBlockData originalBlockData = ((CraftBlockData) block.getBlockData()).getState();
        PacketPlayOutBlockChange revertPacket = new PacketPlayOutBlockChange();

        revertPacket.block = originalBlockData;
        setPacketPosition(revertPacket, blockPos);

        for (Player player : players) {
            if (player.isOnline() && player.getLocation().distanceSquared(block.getLocation()) < 1024) {
                ((CraftPlayer) player).getHandle().playerConnection.sendPacket(changePacket);

                Bukkit.getScheduler().runTaskLater(BattleBeasts.getInstance(), () -> {
                    if (player.isOnline() && player.getWorld().equals(block.getWorld())) {
                        ((CraftPlayer) player).getHandle().playerConnection.sendPacket(revertPacket);
                    }
                }, durationTicks);
            }
        }
    }

    public static void sendBlockRipplePacket(Location loc, BlockData blockData) {

        if (loc.getWorld() == null) return;

        World nmsWorld = ((CraftWorld) loc.getWorld()).getHandle();
        IBlockData nmsBlockData = ((CraftBlockData) blockData).getState();

        EntityFallingBlock fallingBlock = new EntityFallingBlock(nmsWorld, loc.getX() + 0.5, loc.getY() + 1,
                loc.getZ() + 0.5, nmsBlockData);

        fallingBlock.dropItem = false;

        PacketPlayOutSpawnEntity spawnPacket = new PacketPlayOutSpawnEntity(fallingBlock, 70,
                net.minecraft.server.v1_13_R2.Block.getCombinedId(nmsBlockData));
        PacketPlayOutEntityDestroy destroyPacket = new PacketPlayOutEntityDestroy(fallingBlock.getId());

        for (Player player : loc.getWorld().getPlayers()) {
            if (player.getLocation().distanceSquared(loc) < 2500) {
                PlayerConnection connection = ((CraftPlayer) player).getHandle().playerConnection;
                connection.sendPacket(spawnPacket);

                Bukkit.getScheduler().runTaskLater(BattleBeasts.getInstance(), () ->
                    connection.sendPacket(destroyPacket), 4L);
            }
        }
    }

    private static void setPacketPosition(PacketPlayOutBlockChange packet, BlockPosition position) {
        try {
            Field positionField = PacketPlayOutBlockChange.class.getDeclaredField("a");
            positionField.setAccessible(true);
            positionField.set(packet, position);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            BattleBeasts.getInstance().getLogger().log(Level.WARNING, "Could not set packet position.", e);
        }
    }
}
