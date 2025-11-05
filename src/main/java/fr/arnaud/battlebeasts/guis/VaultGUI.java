package fr.arnaud.battlebeasts.guis;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.database.dao.PlayerProfileDAO;
import fr.arnaud.battlebeasts.models.PlayerProfile;
import fr.arnaud.battlebeasts.models.VaultItem;
import fr.arnaud.battlebeasts.utils.InventoryBuilder;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class VaultGUI extends InventoryBuilder {

    private final PlayerProfile profile;
    private final PlayerProfileDAO dao = new PlayerProfileDAO();

    public VaultGUI(Player player) {
        super(player, ChatColor.DARK_GRAY + "Vault", null, 9*3);

        this.profile = BattleBeasts.getInstance().getPlayerProfileManager().getProfile(player.getUniqueId());

        if (profile == null) close();
    }

    @Override
    public void createItems(Player player, Inventory inventory) {

        ItemStack itemStack = null;

        for (VaultItem vaultItem : profile.getVaultContents()) {
            if ("VIAL".equalsIgnoreCase(vaultItem.getItemType())) {
                itemStack = BattleBeasts.getInstance().getVialManager().getTemplate(vaultItem.getItemTemplateId()).getItem();
            } else if ("WEAPON".equalsIgnoreCase(vaultItem.getItemType())) {
                itemStack = BattleBeasts.getInstance().getWeaponManager().getWeaponItem(
                        BattleBeasts.getInstance().getWeaponManager().getTemplate(vaultItem.getItemTemplateId())
                );
            } else if ("EGG".equalsIgnoreCase(vaultItem.getItemType())) {
                itemStack = BattleBeasts.getInstance().getHatcherEggManager().getTemplate(vaultItem.getItemTemplateId())
                        .getItem();
            }

            if (itemStack != null) {
                itemStack.setAmount(vaultItem.getQuantity());
                addItem(inventory.firstEmpty(), itemStack);
            }
        }
    }
}
