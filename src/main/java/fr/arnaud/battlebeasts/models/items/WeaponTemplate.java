package fr.arnaud.battlebeasts.models.items;

import fr.arnaud.battlebeasts.game.ability.WeaponAbility;
import fr.arnaud.battlebeasts.models.Stats;
import fr.arnaud.battlebeasts.models.cards.CardType;
import org.bukkit.ChatColor;
import org.bukkit.Material;

import java.util.List;
import java.util.stream.Collectors;

public class WeaponTemplate {

    private final String id;
    private final String displayName;
    private final Material material;
    private final List<String> lore;
    private final CardType requiredType;
    private final Stats bonusStats;
    private final WeaponAbility ability;

    public WeaponTemplate(String id, String displayName, Material material, List<String> lore, CardType requiredType, Stats bonusStats, WeaponAbility ability) {
        this.id = id;
        this.displayName = displayName;
        this.material = material;
        this.lore = lore;
        this.requiredType = requiredType;
        this.bonusStats = bonusStats;
        this.ability = ability;
    }

    public String getId() { return id; }
    public String getDisplayName() { return ChatColor.translateAlternateColorCodes('&', displayName); }
    public Material getMaterial() { return material; }
    public CardType getRequiredType() { return requiredType; }
    public Stats getBonusStats() { return bonusStats; }
    public WeaponAbility getAbility() { return ability; }

    public List<String> getLore() {
        return lore.stream()
                .map(l -> ChatColor.translateAlternateColorCodes('&', l))
                .collect(Collectors.toList());
    }
}
