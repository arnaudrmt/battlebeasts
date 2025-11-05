package fr.arnaud.battlebeasts.managers.util;

import de.tr7zw.nbtapi.NBTItem;
import fr.arnaud.battlebeasts.utils.ItemBuilder;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public class ItemManager {

    private ItemStack joinQueueItem;
    private ItemStack leaveQueueItem;

    public ItemManager() {
        buildItems();
    }

    private void buildItems() {

        ItemStack joinQueueItemBuilder = new ItemBuilder(Material.PLAYER_HEAD, ChatColor.BLUE + "" + ChatColor.BOLD + "Join Matchmaking")
                .setTexture("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNDIzZWMxYzNkNjhmZDY3N2Q1ZDRlNmZjNGIxYjYxMDZmZDVmNmM0MWRhNDM4NmY1ZTZiODc1ODEyMTg2N2QzIn19fQ==")
                .setLore("", ChatColor.GRAY + "Right-click to find an opponent!")
                .build();

        NBTItem nbtItemJoinQueue = new NBTItem(joinQueueItemBuilder);
        nbtItemJoinQueue.setString("battlebeasts_item", "server_item");
        nbtItemJoinQueue.setString("item_type", "join_matchmaking");

        joinQueueItem = nbtItemJoinQueue.getItem();

        ItemStack leaveQueueItemBuilder = new ItemBuilder(Material.PLAYER_HEAD, ChatColor.RED + "" + ChatColor.BOLD + "Leave Matchmaking")
                .setTexture("eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvM2U2MjMyMTFiZGE1ZGQ1YWI5ZTc2MDMwZjg2YjFjNDczMGI5ODg3MjZlZWY2YTNhYjI4YWExYzFmN2Q4NTAifX19")
                .setLore("", ChatColor.GRAY + "You are currently in the queue.", ChatColor.GRAY + "Right-click to leave.")
                .build();

        NBTItem nbtItemLeaveQueue = new NBTItem(leaveQueueItemBuilder);
        nbtItemLeaveQueue.setString("battlebeasts_item", "server_item");
        nbtItemLeaveQueue.setString("item_type", "leave_matchmaking");

        leaveQueueItem = nbtItemLeaveQueue.getItem();
    }

    public ItemStack getJoinQueueItem() {
        return joinQueueItem;
    }

    public ItemStack getLeaveQueueItem() {
        return leaveQueueItem;
    }
}
