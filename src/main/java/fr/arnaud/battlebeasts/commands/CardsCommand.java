package fr.arnaud.battlebeasts.commands;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.database.dao.CardDAO;
import fr.arnaud.battlebeasts.models.PlayerProfile;
import fr.arnaud.battlebeasts.models.cards.CardTemplate;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class CardsCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!(sender instanceof Player)) {
            sender.sendMessage("Only a player can execute this command.");
            return true;
        }

        Player player = (Player) sender;

        if (args.length < 2 || args.length > 3) {
            player.sendMessage(ChatColor.RED + "Wrong syntax: /cards <add|deck> <card_id> <deck-slot>");
            return true;
        }

        PlayerProfile profile = BattleBeasts.getInstance().getPlayerProfileManager().getProfile(player.getUniqueId());

        if (profile == null) {
            player.sendMessage(ChatColor.RED + "You do not have a profile.");
            return true;
        }

        if (args[0].equalsIgnoreCase("add")) {

            CardTemplate cardTemplate = BattleBeasts.getInstance().getCardManager().getTemplate(args[1]);

            if (cardTemplate == null) {
                player.sendMessage(ChatColor.RED + "This card ID does not exist.");
                return true;
            }

            new CardDAO().createNewCardForProfile(profile.getProfileId(), cardTemplate.getId());
            player.sendMessage(ChatColor.GREEN + "You have successfully created a new " + cardTemplate.getDisplayName());
            return true;
        }

        if (args[0].equalsIgnoreCase("deck")) {

            int cardId = Integer.parseInt(args[1]);
            int deckSlot = Integer.parseInt(args[2]);

            if (deckSlot < 1 || deckSlot > 5) {
                player.sendMessage(ChatColor.RED + "A card can only be in position 1 to 5.");
                return true;
            }

            try {
                new CardDAO().updateDeckSlotAsync(profile.getProfileId(), cardId, deckSlot);
            } catch (Exception e) {
                player.sendMessage(ChatColor.RED + "Please enter a valid card ID.");
                return true;
            }

            player.sendMessage(ChatColor.GREEN + "You have successfully placed the " + cardId + " card in slot " + deckSlot);
            return true;
        }

        player.sendMessage(ChatColor.RED + "Wrong syntax: /cards <add|deck> <card_id> <deck-slot>");
        return true;
    }
}
