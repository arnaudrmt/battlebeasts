package fr.arnaud.battlebeasts.game.boss;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.config.ConfigLoader;
import fr.arnaud.battlebeasts.game.boss.impl.*;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import fr.arnaud.battlebeasts.models.Stats;
import fr.arnaud.battlebeasts.models.bosses.BossTemplate;
import net.minecraft.server.v1_13_R2.World;
import net.minecraft.server.v1_13_R2.WorldServer;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v1_13_R2.CraftWorld;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class BossManager {

    private final BattleBeasts plugin;

    private final Map<String, Class<? extends AbstractBossController>> controllerRegistry = new ConcurrentHashMap<>();
    private Map<String, BossTemplate> bossTemplates = new ConcurrentHashMap<>();

    public BossManager(BattleBeasts plugin) {
        this.plugin = BattleBeasts.getInstance();
        loadTemplates();
        registerControllers();
    }

    public Entity spawnBossEntity(String bossId, Location location) {

        BossTemplate template = bossTemplates.get(bossId);
        java.util.function.Function<World, IBattleBeast> bossFactory =
                template == null ? null : plugin.getMobManager().getEntityRegistry().get(template.getEntityType());

        if (location == null || location.getWorld() == null || template == null || bossFactory == null) return null;

        WorldServer nmsWorld = ((CraftWorld) location.getWorld()).getHandle();
        IBattleBeast bossBeast = bossFactory.apply(nmsWorld);

        if (bossBeast == null) return null;

        bossBeast.applyBattleBeastsData(null, template.getDisplayName(), template.getBaseStats());

        net.minecraft.server.v1_13_R2.Entity nmsEntity = (net.minecraft.server.v1_13_R2.Entity) bossBeast;
        nmsEntity.setPositionRotation(location.getX(), location.getY(), location.getZ(),
                location.getYaw(), location.getPitch());

        nmsWorld.addEntity(nmsEntity);

        return nmsEntity.getBukkitEntity();
    }

    public void loadTemplates() {

        ConfigLoader<BossTemplate> bossLoader = new ConfigLoader<>("bosses.yml", "bosses");

        this.bossTemplates = bossLoader.loadItems(section -> {

            String id = section.getName();
            String displayName = section.getString("display-name", "Unnamed");
            String texture = section.getString("texture", "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOTY4M2RjN2JjNmRiZGI1ZGM0MzFmYmUyOGRjNGI5YWU2MjViOWU1MzE3YTI5ZjJjNGVjZmU3YmY1YWU1NmMzOCJ9fX0=");
            String rewardEggId = section.getString("reward-egg-id");
            List<String> lore = section.getStringList("lore");

            EntityType entityType = bossLoader.getEnumOrDefault(EntityType.class, section.getString("entity-type"),
                    EntityType.ZOMBIE);

            Stats baseStats = new Stats(
                    section.getInt("base-stats.health", 1),
                    section.getInt("base-stats.strength", 1),
                    section.getInt("base-stats.defense", 1),
                    section.getInt("base-stats.attack-speed", 1),
                    section.getInt("base-stats.crit-chance", 1),
                    section.getInt("base-stats.speed", 1)
            );

            return new BossTemplate(id, displayName, texture, rewardEggId, lore, entityType, baseStats);
        });
    }

    public void registerControllers() {
        controllerRegistry.put("abyssal_creeper", AbyssalCreeperBoss.class);
        controllerRegistry.put("cursed_soul", CursedSoulBoss.class);
        controllerRegistry.put("blight_spitter", BlightSpitterBoss.class);
        controllerRegistry.put("shadowmancer", ShadowmancerBoss.class);
        controllerRegistry.put("end_rager", EndRagerBoss.class);
    }

    public AbstractBossController createController(String bossId) {
        try {
            return controllerRegistry.get(bossId).getConstructor().newInstance();
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Could not create Controller for boss: " + bossId, e);
            return null;
        }
    }

    public BossTemplate getTemplate(String bossId) {
        return bossTemplates.get(bossId);
    }

    public Map<String, BossTemplate> getBossTemplates() {
        return bossTemplates;
    }
}
