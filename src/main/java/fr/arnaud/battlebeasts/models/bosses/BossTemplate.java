package fr.arnaud.battlebeasts.models.bosses;

import fr.arnaud.battlebeasts.models.Stats;
import org.bukkit.ChatColor;
import org.bukkit.entity.EntityType;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class BossTemplate {

    private final String id;
    private final String displayName;
    private final String texture;
    private final String rewardEggId;
    private final List<String> lore;
    private final EntityType entityType;
    private final Stats baseStats;

    public BossTemplate(String id, String displayName, String texture, String rewardEggId, List<String> lore,
                        EntityType entityType, Stats baseStats) {
        this.id = id;
        this.displayName = displayName;
        this.texture = texture;
        this.rewardEggId = rewardEggId;
        this.lore = lore;
        this.entityType = entityType;
        this.baseStats = baseStats;
    }

    public String getId() { return id; }
    public String getDisplayName() { return ChatColor.translateAlternateColorCodes('&', displayName); }
    public String getTexture() { return texture; }
    public String getRewardEggId() { return rewardEggId; }

    public List<String> getLore() {
        return lore.stream()
                .map(l -> ChatColor.translateAlternateColorCodes('&', l))
                .collect(Collectors.toList());
    }

    public EntityType getEntityType() { return entityType; }
    public Stats getBaseStats() { return baseStats; }
}
