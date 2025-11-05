package fr.arnaud.battlebeasts.managers.player;

import de.tr7zw.nbtapi.NBTItem;
import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.config.ConfigLoader;
import fr.arnaud.battlebeasts.game.ability.NoAbility;
import fr.arnaud.battlebeasts.game.ability.WeaponAbility;
import fr.arnaud.battlebeasts.game.ability.archer.CorrosiveTipAbility;
import fr.arnaud.battlebeasts.game.ability.archer.RapidFireAbility;
import fr.arnaud.battlebeasts.game.ability.berserker.CleaveAbility;
import fr.arnaud.battlebeasts.game.ability.berserker.RampageAbility;
import fr.arnaud.battlebeasts.game.ability.mage.FrostNovaAbility;
import fr.arnaud.battlebeasts.game.ability.mage.MeteorShowerAbility;
import fr.arnaud.battlebeasts.game.ability.support.HealingAuraAbility;
import fr.arnaud.battlebeasts.game.ability.support.ManaBurnAbility;
import fr.arnaud.battlebeasts.game.ability.tank.RetaliateAbility;
import fr.arnaud.battlebeasts.game.ability.tank.SeismicSlamAbility;
import fr.arnaud.battlebeasts.models.Stats;
import fr.arnaud.battlebeasts.models.cards.CardType;
import fr.arnaud.battlebeasts.models.items.WeaponTemplate;
import fr.arnaud.battlebeasts.utils.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.function.Function;

public class WeaponManager {

    private final BattleBeasts plugin;

    private final Map<String, Function<ConfigurationSection, WeaponAbility>> abilityRegistry = new HashMap<>();
    private Map<String, WeaponTemplate> weaponTemplates = new HashMap<>();

    public WeaponManager(BattleBeasts plugin) {
        this.plugin = plugin;
        registerAbilities();
    }

    public void loadTemplates() {

        ConfigLoader<WeaponTemplate> weaponLoader = new ConfigLoader<>("weapons.yml", "weapons");

        this.weaponTemplates = weaponLoader.loadItems(section -> {

            String id = section.getName();
            String displayName = section.getString("display-name", "Unnamed");
            List<String> lore = section.getStringList("lore");

            Material material = weaponLoader.getEnumOrDefault(Material.class, section.getString("material"), Material.STICK);
            CardType requiredType = weaponLoader.getEnumOrDefault(CardType.class, section.getString("required-type"),
                    CardType.BERSERKER);

            ConfigurationSection statsSection = section.getConfigurationSection("bonus-stats");
            Stats bonusStats = new Stats(0, 0, 0, 0, 0, 0);
            if (statsSection != null) {
                bonusStats = new Stats(
                        statsSection.getInt("health", 0),
                        statsSection.getInt("strength", 0),
                        statsSection.getInt("defense", 0),
                        statsSection.getInt("attack-speed", 0),
                        statsSection.getInt("crit-chance", 0),
                        statsSection.getInt("speed", 0)
                );
            }

            WeaponAbility ability = loadAbilityFromConfig(section.getConfigurationSection("ability"));

            return new WeaponTemplate(id, displayName, material, lore, requiredType, bonusStats, ability);
        });
    }

    public ItemStack getWeaponItem(WeaponTemplate template) {

        if (template == null || template.getMaterial() == null || template.getDisplayName() == null || template.getLore() == null) {
            plugin.getLogger().info("Could not create item for weapon.");
            return new ItemStack(Material.TRIPWIRE_HOOK);
        }

        ItemBuilder weaponItem = new ItemBuilder(template.getMaterial(), template.getDisplayName())
                .setLore(template.getLore())
                .addFlag(ItemFlag.HIDE_ATTRIBUTES);

        NBTItem nbtItem = new NBTItem(weaponItem.build());
        nbtItem.setString("battlebeasts_item_type", "weapon");
        nbtItem.setString("weapon_id", template.getId());

        return nbtItem.getItem();
    }

    public WeaponTemplate getTemplateFromItem(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return null;

        NBTItem nbtItem = new NBTItem(item);
        return nbtItem.hasKey("weapon_id") ? getTemplate(nbtItem.getString("weapon_id")) : null;
    }

    public void registerAbilities() {
        abilityRegistry.put("RAMPAGE", section -> new RampageAbility());
        abilityRegistry.put("CLEAVE", section -> new CleaveAbility());
        abilityRegistry.put("RETALIATE", section -> new RetaliateAbility());
        abilityRegistry.put("SEISMIC_SLAM", section -> new SeismicSlamAbility(section.getInt("cooldown", 30)));
        abilityRegistry.put("RAPID_FIRE", section -> new RapidFireAbility(section.getInt("cooldown", 30)));
        abilityRegistry.put("CORROSIVE_TIP", section -> new CorrosiveTipAbility());
        abilityRegistry.put("FROST_NOVA", section -> new FrostNovaAbility(section.getInt("cooldown", 30)));
        abilityRegistry.put("METEOR_SHOWER", section -> new MeteorShowerAbility(section.getInt("cooldown", 30)));
        abilityRegistry.put("HEALING_AURA", section -> new HealingAuraAbility());
        abilityRegistry.put("MANA_BURN", section -> new ManaBurnAbility(section.getInt("cooldown", 30)));
    }

    public WeaponAbility loadAbilityFromConfig(ConfigurationSection abilitySection) {
        if (abilitySection == null || abilitySection.getString("type") == null) return new NoAbility();

        return abilityRegistry.getOrDefault(
                abilitySection.getString("type", "").toUpperCase(),
                section -> new NoAbility()
        ).apply(abilitySection);
    }

    public WeaponTemplate getRandomWeapon() {
        if (weaponTemplates.isEmpty()) return null;

        ArrayList<WeaponTemplate> weapons = new ArrayList<>(weaponTemplates.values());
        return weapons.get(new Random().nextInt(weapons.size()));
    }

    public WeaponTemplate getTemplate(String id) {
        return weaponTemplates.get(id);
    }
}
