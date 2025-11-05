package fr.arnaud.battlebeasts.managers.player;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import fr.arnaud.battlebeasts.models.Stats;
import fr.arnaud.battlebeasts.models.cards.Card;
import fr.arnaud.battlebeasts.models.cards.CardTemplate;
import fr.arnaud.battlebeasts.models.items.WeaponTemplate;
import fr.arnaud.battlebeasts.nms.v1_13_R2.mobs.impl.*;
import fr.arnaud.battlebeasts.utils.CombatUtils;
import net.minecraft.server.v1_13_R2.*;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v1_13_R2.CraftWorld;
import org.bukkit.craftbukkit.v1_13_R2.inventory.CraftItemStack;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Vector;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import java.util.logging.Level;

public class MobManager {

    private final BattleBeasts plugin;
    private final Map<EntityType, Function<World, IBattleBeast>> entityRegistry = new EnumMap<>(EntityType.class);

    public MobManager(BattleBeasts plugin) {
        this.plugin = plugin;
        registerEntities();
    }

    public void registerEntities() {

        entityRegistry.put(EntityType.SKELETON, CustomSkeleton::new);
        entityRegistry.put(EntityType.ZOMBIE, CustomZombie::new);
        entityRegistry.put(EntityType.WITCH, CustomWitch::new);
        entityRegistry.put(EntityType.CREEPER, CustomCreeper::new);
        entityRegistry.put(EntityType.VEX, CustomVex::new);
        entityRegistry.put(EntityType.CAVE_SPIDER, CustomCaveSpider::new);
        entityRegistry.put(EntityType.WITHER_SKELETON, CustomWitherSkeleton::new);
        entityRegistry.put(EntityType.ENDERMAN, CustomEnderman::new);
        entityRegistry.put(EntityType.HUSK, CustomHusk::new);
        entityRegistry.put(EntityType.STRAY, CustomStray::new);
        entityRegistry.put(EntityType.EVOKER, CustomEvoker::new);
        entityRegistry.put(EntityType.BLAZE, CustomBlaze::new);

        entityRegistry.put(EntityType.SILVERFISH, CustomSilverfish::new);

        plugin.getLogger().log(Level.INFO, "Registered " + entityRegistry.size() + " custom mob types.");
    }

    public org.bukkit.entity.Entity spawnBattleCard(Card card, Vector plotOrigin, Location location) {

        Vector mobPosition = location.clone().toVector();
        Vector direction = plotOrigin.clone().subtract(mobPosition).setY(0);
        location.setDirection(direction);

        IBattleBeast battleBeast = createBaseEntity(card, location);
        if (battleBeast == null) return null;

        Entity entity = addAndReturnEntity(battleBeast, location);

        CombatUtils.updateDisplayName((LivingEntity) battleBeast.getBukkitEntity());

        if (entity != null) Bukkit.getScheduler().runTaskLater(plugin, () -> CombatUtils.forceHeadRotation(entity), 5L);

        return entity;
    }

    public org.bukkit.entity.Entity spawnPedestalCard(Card card, Location location) {

        IBattleBeast battleBeast = createBaseEntity(card, location);
        if (battleBeast == null) return null;

        ((EntityInsentient) battleBeast).setNoAI(true);
        ((EntityInsentient) battleBeast).setSilent(true);

        ((EntityInsentient) battleBeast).setCustomName(new ChatComponentText(
                ChatColor.GRAY + "[Lvl " +
                        BattleBeasts.getInstance().getLevelingManager().getLevelFromExperience(card.getExperience())
                        + "] " + card.getTemplate().getDisplayName()
        ));

        return addAndReturnEntity(battleBeast, location);
    }

    private IBattleBeast createBaseEntity(Card card, Location location) {

        CardTemplate template = plugin.getCardManager().getTemplate(card.getTemplateId());
        if (location.getWorld() == null || template == null || entityRegistry.get(template.getEntityType()) == null) {
            return null;
        }

        Function<World, IBattleBeast> mobFactory = entityRegistry.get(template.getEntityType());

        WorldServer nmsWorld = ((CraftWorld) location.getWorld()).getHandle();
        IBattleBeast battleBeast = mobFactory.apply(nmsWorld);

        battleBeast.setCard(card);
        Stats finalStats = calculateFinalStats(card, template);
        battleBeast.applyBattleBeastsData(null, template.getDisplayName(), finalStats);

        setMobEquipment(battleBeast, card);

        return battleBeast;
    }

    private org.bukkit.entity.Entity addAndReturnEntity(IBattleBeast battleBeast, Location location) {

        if (location.getWorld() == null) return null;

        net.minecraft.server.v1_13_R2.Entity nmsEntity = (net.minecraft.server.v1_13_R2.Entity) battleBeast;
        nmsEntity.setPositionRotation(location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch());

        ((CraftWorld) location.getWorld()).getHandle().addEntity(nmsEntity);

        return nmsEntity.getBukkitEntity();
    }

    public void setMobEquipment(IBattleBeast battleBeast, Card card) {

        EntityLiving nmsMob = (EntityLiving) battleBeast;

        if (card.getEquippedWeaponId() == null) return;

        WeaponTemplate weaponTemplate = plugin.getWeaponManager().getTemplate(card.getEquippedWeaponId());
        if (weaponTemplate == null) return;

        ItemStack bukkitWeapon = new ItemStack(weaponTemplate.getMaterial());
        ItemMeta meta = bukkitWeapon.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(weaponTemplate.getDisplayName());
            bukkitWeapon.setItemMeta(meta);
        }

        net.minecraft.server.v1_13_R2.ItemStack nmsWeapon = CraftItemStack.asNMSCopy(bukkitWeapon);
        nmsMob.setSlot(EnumItemSlot.MAINHAND, nmsWeapon);
    }

    public Stats calculateFinalStats(Card card, CardTemplate template) {

        int level = plugin.getLevelingManager().getLevelFromExperience(card.getExperience());

        Stats finalStats = new Stats(
                template.getBaseStats().getHealth() + (level * 5),
                template.getBaseStats().getStrength() + (level),
                template.getBaseStats().getDefense() + (level),
                template.getBaseStats().getAttackSpeed(),
                template.getBaseStats().getCritChance(),
                template.getBaseStats().getSpeed()
        );

        finalStats.add(card.getBonusStats());

        if (card.getEquippedWeaponId() != null) {
            WeaponTemplate weapon = plugin.getWeaponManager().getTemplate(card.getEquippedWeaponId());
            if (weapon != null) {
                if (template.getType() == weapon.getRequiredType()) {
                    finalStats.add(weapon.getBonusStats());
                }
            }
        }

        return finalStats;
    }

    public Map<EntityType, Function<World, IBattleBeast>> getEntityRegistry() {
        return entityRegistry;
    }
}
