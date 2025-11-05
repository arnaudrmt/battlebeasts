package fr.arnaud.battlebeasts.commands;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.database.dao.PlayerProfileDAO;
import fr.arnaud.battlebeasts.models.PlayerProfile;
import fr.arnaud.battlebeasts.models.items.WeaponTemplate;
import fr.arnaud.battlebeasts.models.vials.VialTemplate;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ItemsCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!(sender instanceof Player)) {
            sender.sendMessage("Only a player can execute this command.");
            return true;
        }

        Player player = (Player) sender;

        if (args.length != 2) {
            player.sendMessage(ChatColor.RED + "Wrong syntax: /items <weapon|vial> <id>");
            return true;
        }

        PlayerProfile profile = BattleBeasts.getInstance().getPlayerProfileManager().getProfile(player.getUniqueId());

        if (profile == null) {
            player.sendMessage(ChatColor.RED + "You do not have a profile.");
            return true;
        }

        if (args[0].equalsIgnoreCase("weapon")) {

            WeaponTemplate weaponTemplate = BattleBeasts.getInstance().getWeaponManager().getTemplate(args[1]);

            if (weaponTemplate == null) {
                player.sendMessage(ChatColor.RED + "This weapon ID does not exist.");
                return true;
            }

            new PlayerProfileDAO().addItemToVaultAsync(profile.getProfileId(), weaponTemplate.getId(), "WEAPON", 1);
            player.sendMessage(ChatColor.GREEN + "You have successfully added to your vault a " + weaponTemplate.getDisplayName());
            return true;
        }

        if (args[0].equalsIgnoreCase("vial")) {

            VialTemplate vialTemplate = BattleBeasts.getInstance().getVialManager().getTemplate(args[1]);

            if (vialTemplate == null) {
                player.sendMessage(ChatColor.RED + "This vial ID does not exist.");
                return true;
            }

            new PlayerProfileDAO().addItemToVaultAsync(profile.getProfileId(), vialTemplate.getId(), "VIAL", 1);
            player.sendMessage(ChatColor.GREEN + "You have successfully added to your vault a " + vialTemplate.getDisplayName());
            return true;
        }

        player.sendMessage(ChatColor.RED + "Wrong syntax: /items <weapon|vial> <id>");
        return true;
    }
}
