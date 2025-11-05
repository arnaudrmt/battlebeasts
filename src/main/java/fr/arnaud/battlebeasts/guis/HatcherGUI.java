package fr.arnaud.battlebeasts.guis;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.database.dao.CardDAO;
import fr.arnaud.battlebeasts.database.dao.PlayerProfileDAO;
import fr.arnaud.battlebeasts.models.HatchingProgress;
import fr.arnaud.battlebeasts.models.PlayerProfile;
import fr.arnaud.battlebeasts.models.cards.Card;
import fr.arnaud.battlebeasts.models.items.HatcherEggTemplate;
import fr.arnaud.battlebeasts.utils.InventoryBuilder;
import fr.arnaud.battlebeasts.utils.ItemBuilder;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Objects;
import java.util.concurrent.TimeUnit;

public class HatcherGUI extends InventoryBuilder {

    private final BattleBeasts plugin;
    private final PlayerProfile profile;

    public HatcherGUI(Player player) {
        super(player, "Card Hatcher", player, 9 * 3, false);
        this.plugin = BattleBeasts.getInstance();
        this.profile = plugin.getPlayerProfileManager().getProfile(player.getUniqueId());
    }

    @Override
    public void createItems(Player player, Inventory inventory) {
        if (profile == null) return;
        HatchingProgress progress = profile.getHatchingProgress();

        ItemStack grayPane = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE, " ").build();
        for (int i = 0; i < 27; i++) {
            if (i != 13) addItem(i, grayPane);
        }

        if (progress == null) {

            ItemStack startHatchingItem = new ItemBuilder(Material.GREEN_STAINED_GLASS_PANE,
                    ChatColor.GREEN + "" + ChatColor.BOLD + "Start Hatching")
                    .setLore(
                            "",
                            ChatColor.GRAY + "Your hatcher is currently empty.",
                            "",
                            ChatColor.YELLOW + "» Click to select an egg from your Vault."
                    ).build();

            addItem(13, startHatchingItem, event -> {

                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
                new EggSelectionGUI(player).open();
            });

        } else {

            HatcherEggTemplate egg = plugin.getHatcherEggManager().getTemplate(progress.getEggId());
            if (egg == null) return;

            long timeLeftMillis = progress.getHatchFinishTimestamp().getTime() - System.currentTimeMillis();

            if (timeLeftMillis > 0) {

                ItemStack clockItem = new ItemBuilder(Material.CLOCK, ChatColor.AQUA + "Hatching in Progress...")
                        .setLore(
                                "",
                                ChatColor.GRAY + "Hatching: " + egg.getDisplayName(),
                                "",
                                ChatColor.GRAY + "Time Remaining:",
                                ChatColor.YELLOW + formatTime(timeLeftMillis)
                        ).build();
                addItem(13, clockItem);
            } else {

                ItemStack claimItem = new ItemBuilder(Material.PLAYER_HEAD,
                        ChatColor.AQUA + "" + ChatColor.BOLD + "READY TO HATCH!")
                        .setTexture(egg.getTexture())
                        .setLore(
                                "",
                                ChatColor.GRAY + "Your " + egg.getDisplayName() + ChatColor.GRAY + " is ready!",
                                "",
                                ChatColor.YELLOW + "» Click to claim your new card!"
                        ).build();

                addItem(13, claimItem, event -> {
                    claimHatchedEgg(profile, egg.getMobIdToHatch());
                    player.sendMessage(ChatColor.GREEN + "Congratulations on your new card!");
                    player.closeInventory();
                });
            }
        }
    }

    private void claimHatchedEgg(PlayerProfile profile, String mobTemplateId) {

        profile.setHatchingProgress(null);
        new PlayerProfileDAO().clearHatchingProgressAsync(profile.getProfileId());

        CardDAO cardDAO = new CardDAO();
        Card newCard = cardDAO.createNewCardForProfile(profile.getProfileId(), mobTemplateId);

        long deckSize = profile.getActiveDeck().stream().filter(Objects::nonNull).count();
        if (deckSize < 5) {
            profile.getActiveDeck().add(newCard);
            cardDAO.updateDeckSlotAsync(profile.getProfileId(), newCard.getDatabaseId(), (int) deckSize + 1);
        }
        plugin.getLabManager().respawnPedestalMobs(getPlayer());
    }

    private String formatTime(long millis) {
        if (millis < 0) return "0s";
        long hours = TimeUnit.MILLISECONDS.toHours(millis);
        millis -= TimeUnit.HOURS.toMillis(hours);
        long minutes = TimeUnit.MILLISECONDS.toMinutes(millis);
        millis -= TimeUnit.MINUTES.toMillis(minutes);
        long seconds = TimeUnit.MILLISECONDS.toSeconds(millis);

        return String.format("%02dh %02dm %02ds", hours, minutes, seconds);
    }
}