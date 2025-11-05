package fr.arnaud.battlebeasts.guis;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.game.boss.BossManager;
import fr.arnaud.battlebeasts.models.PlayerProfile;
import fr.arnaud.battlebeasts.models.bosses.BossTemplate;
import fr.arnaud.battlebeasts.utils.InventoryBuilder;
import fr.arnaud.battlebeasts.utils.ItemBuilder;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class BossSelectorGUI extends InventoryBuilder {

    private final PlayerProfile profile;
    private final BossManager bossManager;

    public BossSelectorGUI(Player player) {
        super(player, ChatColor.GRAY + "Fight a boss", null, 3 * 9);

        this.profile = BattleBeasts.getInstance().getPlayerProfileManager().getProfile(player.getUniqueId());
        this.bossManager = BattleBeasts.getInstance().getBossManager();
    }

    @Override
    public void createItems(Player player, Inventory inventory) {

        ArrayList<BossTemplate> allBosses = new ArrayList<>(bossManager.getBossTemplates().values());

        for (BossTemplate boss : allBosses) {
            boolean defeated = profile.hasDefeatedBoss(boss.getId());

            ItemStack bossItem = new ItemBuilder(Material.PLAYER_HEAD,
                    boss.getDisplayName())
                    .setTexture(boss.getTexture())
                    .setLore(defeated ? List.of("", ChatColor.RED + "" + ChatColor.BOLD + "DEFEATED!") : boss.getLore())
                    .build();

            addItem(inventory.firstEmpty(), bossItem, (e) -> {
                if (defeated) return;

                player.sendMessage(ChatColor.GRAY + "Preparing the arena for " + boss.getDisplayName());
                BattleBeasts.getInstance().getArenaManager().startBossFight(player, boss.getId());
            });
        }
    }
}
