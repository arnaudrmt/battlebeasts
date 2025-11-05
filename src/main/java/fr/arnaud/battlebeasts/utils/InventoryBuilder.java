package fr.arnaud.battlebeasts.utils;

import fr.arnaud.battlebeasts.BattleBeasts;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Base class to build GUI menus easily.
 * Handles item registration, click actions, and simple animations.
 * Updated for 1.13.2 to support custom inventory UIs via resource packs.
 */
public abstract class InventoryBuilder implements Listener {

    private final Player player;
    private final String title;
    private final Player owner;
    private final int size;
    private final Map<Player, Inventory> inventories = new HashMap<>();
    private final Map<Integer, Consumer<InventoryClickEvent>> actions = new HashMap<>();
    private final List<BukkitTask> animations = new ArrayList<>();

    private final boolean useCustomUI;

    /**
     * @param player The player for whom the inventory is built.
     * @param title The title of the inventory. Can be a standard title or a custom UI string.
     * @param owner The owner of the inventory.
     * @param size The size of the inventory.
     */
    public InventoryBuilder(Player player, String title, Player owner, int size) {
        this(player, title, owner, size, false);
    }

    /**
     * @param player The player for whom the inventory is built.
     * @param title The title of the inventory.
     * @param owner The owner of the inventory.
     * @param size The size of the inventory.
     * @param useCustomUI Set to true if the title contains special characters for a custom UI.
     */
    public InventoryBuilder(Player player, String title, Player owner, int size, boolean useCustomUI) {
        this.player = player;
        this.title = title;
        this.owner = owner;
        this.size = size;
        this.useCustomUI = useCustomUI;
    }

    /**
     * Create and populate the inventory items.
     */
    public abstract void createItems(Player player, Inventory inventory);

    /**
     * Opens the GUI for the player.
     */
    public void open() {
        String inventoryTitle = useCustomUI ? ChatColor.translateAlternateColorCodes('&', title) : title;

        Inventory inventory = Bukkit.createInventory(owner, size, inventoryTitle);
        inventories.put(player, inventory);
        createItems(player, inventory);
        player.openInventory(inventory);
        Bukkit.getPluginManager().registerEvents(this, BattleBeasts.getInstance());
    }

    /**
     * Add an item without a click action.
     */
    public void addItem(int slot, ItemStack item) {
        addItem(slot, item, null);
    }

    /**
     * Add an item with an optional click action.
     */
    public void addItem(int slot, ItemStack item, Consumer<InventoryClickEvent> action) {
        actions.put(slot, action);
        getInventory(player).setItem(slot, item);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        Player clicker = (Player) event.getWhoClicked();
        Inventory inv = inventories.get(clicker);

        if (inv == null || !event.getInventory().equals(inv)) return;

        int slot = event.getRawSlot();
        Consumer<InventoryClickEvent> action = actions.get(slot);
        if (action != null) action.accept(event);

        event.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().equals(getInventory(player))) reset();
    }

    /**
     * Animates an item’s display name by cycling through a list of names.
     */
    public void animateItemName(int slot, List<String> names, long period) {
        BukkitTask task = new BukkitRunnable() {
            int index = 0;

            @Override
            public void run() {
                ItemStack item = getInventory(player).getItem(slot);
                if (item == null) return;

                ItemMeta meta = item.getItemMeta();
                if (meta == null) return;

                meta.setDisplayName(names.get(index));
                item.setItemMeta(meta);

                index = (index + 1) % names.size();
            }
        }.runTaskTimer(BattleBeasts.getInstance(), 0L, period);

        animations.add(task);
    }

    /**
     * Closes the GUI and cleans up.
     */
    public void close() {
        player.closeInventory();
        reset();
    }

    /**
     * Cancels animations and unregisters the inventory.
     */
    public void reset() {
        inventories.remove(player);
        animations.forEach(BukkitTask::cancel);
    }

    public Inventory getInventory(Player player) {
        return inventories.get(player);
    }

    public Player getPlayer() {
        return player;
    }
}