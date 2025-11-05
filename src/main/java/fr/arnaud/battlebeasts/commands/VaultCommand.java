package fr.arnaud.battlebeasts.commands;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.guis.VaultGUI;
import fr.arnaud.battlebeasts.models.PlayerProfile;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class VaultCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!(sender instanceof Player)) {
            sender.sendMessage("This command can only be executed by a player.");
            return true;
        }

        if (args.length > 0) {
            sender.sendMessage(ChatColor.RED + "Usage: /hatcher");
            return true;
        }

        Player player = (Player) sender;

        PlayerProfile profile = BattleBeasts.getInstance().getPlayerProfileManager().getProfile(player.getUniqueId());

        if (profile == null) {
            player.sendMessage(ChatColor.RED + "Could not find " + player.getName() + "'s profile.");
            return true;
        }

        new VaultGUI(player).open();

        return true;
    }
}
