package fr.arnaud.battlebeasts.managers.player;

import fr.arnaud.battlebeasts.models.cards.Card;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

public class LevelingManager {

    private static final double BASE_XP = 100;
    private static final double XP_MULTIPLIER = 1.2;

    public int getExperienceForLevel(int level) {
        if (level <= 1) return 0;

        double requiredXp = BASE_XP * (1 - Math.pow(XP_MULTIPLIER, level -1)) / (1 - XP_MULTIPLIER);
        return (int) Math.floor(requiredXp);
    }

    public void addExperience(Card card, int xpToAdd, Player owner) {

        card.setExperience(card.getExperience() + xpToAdd);

        int currentLevel = getLevelFromExperience(card.getExperience() - xpToAdd);
        int newLevel = getLevelFromExperience(card.getExperience());

        for (int level = currentLevel + 1; level <= newLevel; level++) {
            if (owner != null && owner.isOnline()) {
                owner.sendMessage(ChatColor.AQUA + "Your " +
                        card.getTemplate().getDisplayName() +
                        ChatColor.AQUA + " has reached Level " + level + "!");
                owner.playSound(owner.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
            }
        }
    }

    public int getLevelFromExperience(int experience) {

        if (experience < BASE_XP) return 1;

        double level = 1 + Math.log(1 - (experience * (1 - XP_MULTIPLIER)) / BASE_XP) / Math.log(XP_MULTIPLIER);

        return (int) Math.floor(level);
    }
}
