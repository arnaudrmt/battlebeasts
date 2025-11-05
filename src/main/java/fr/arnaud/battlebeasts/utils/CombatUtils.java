package fr.arnaud.battlebeasts.utils;

import fr.arnaud.battlebeasts.BattleBeasts;
import fr.arnaud.battlebeasts.game.entity.IBattleBeast;
import fr.arnaud.battlebeasts.managers.player.CardManager;
import fr.arnaud.battlebeasts.managers.player.WeaponManager;
import fr.arnaud.battlebeasts.models.Stats;
import fr.arnaud.battlebeasts.models.cards.Card;
import fr.arnaud.battlebeasts.models.cards.CardTemplate;
import fr.arnaud.battlebeasts.models.items.WeaponTemplate;
import net.minecraft.server.v1_13_R2.*;
import org.bukkit.ChatColor;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftEntity;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftLivingEntity;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftPlayer;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public class CombatUtils {

    private static final BattleBeasts plugin = BattleBeasts.getInstance();

    public static Stats calculateLiveStats(Card card) {
        CardManager cardManager = plugin.getCardManager();
        WeaponManager weaponManager = plugin.getWeaponManager();

        CardTemplate template = cardManager.getTemplate(card.getTemplateId());
        if (template == null) return new Stats(0, 0, 0, 0, 0, 0);

        int level = plugin.getLevelingManager().getLevelFromExperience(card.getExperience());

        Stats finalStats = new Stats(
                template.getBaseStats().getHealth() + (level * 5),
                template.getBaseStats().getStrength() + level,
                template.getBaseStats().getDefense() + level,
                template.getBaseStats().getAttackSpeed(),
                template.getBaseStats().getCritChance(),
                template.getBaseStats().getSpeed()
        );
        finalStats.add(card.getBonusStats());

        if (card.getEquippedWeaponId() != null) {
            WeaponTemplate weapon = weaponManager.getTemplate(card.getEquippedWeaponId());
            if (weapon != null && template.getType() == weapon.getRequiredType()) {
                finalStats.add(weapon.getBonusStats());
            }
        }
        return finalStats;
    }

    public static void applyCustomDamage(LivingEntity attacker, LivingEntity victim) {
        IBattleBeast attackerBeast = (IBattleBeast) ((CraftLivingEntity) attacker).getHandle();
        IBattleBeast victimBeast = (IBattleBeast) ((CraftLivingEntity) victim).getHandle();

        Card attackerCard = attackerBeast.getCard();
        Card victimCard = victimBeast.getCard();
        if (attackerCard == null || victimCard == null) return;

        Stats attackerStats = calculateLiveStats(attackerCard);
        Stats victimStats = calculateLiveStats(victimCard);

        double damage = attackerStats.getStrength();
        boolean isCritical = false;
        double critChance = attackerStats.getCritChance() / 100.0;
        if (Math.random() < critChance) {
            damage *= 2;
            isCritical = true;
        }

        damage = damage * (100.0 / (100.0 + victimStats.getDefense()));

        WeaponManager weaponManager = plugin.getWeaponManager();
        if (attackerCard.getEquippedWeaponId() != null) {
            WeaponTemplate weapon = weaponManager.getTemplate(attackerCard.getEquippedWeaponId());
            if (weapon != null && weapon.getAbility() != null) {
                damage = weapon.getAbility().onAttack(attackerBeast, victimBeast, damage);
            }
        }
        if (victimCard.getEquippedWeaponId() != null) {
            WeaponTemplate weapon = weaponManager.getTemplate(victimCard.getEquippedWeaponId());
            if (weapon != null && weapon.getAbility() != null) {
                damage = weapon.getAbility().onDamaged(victimBeast, attackerBeast, damage);
            }
        }

        HologramManager.createDamageIndicator(victim.getLocation(), damage, false);
        sendHurtAnimation(victim);

        double newTrueHealth = Math.max(0, victimBeast.getTrueCurrentHealth() - damage);
        victimBeast.setTrueCurrentHealth(newTrueHealth);

        updateDisplayName(victim);

    }

    public static double applyCustomDamageToBoss(LivingEntity attacker, LivingEntity victim) {

        IBattleBeast attackerBeast = (IBattleBeast) ((CraftLivingEntity) attacker).getHandle();
        IBattleBeast victimBeast = (IBattleBeast) ((CraftLivingEntity) victim).getHandle();

        Card attackerCard = attackerBeast.getCard();
        if (attackerCard == null) return 0.0;

        Stats attackerStats = calculateLiveStats(attackerCard);

        double damage = attackerStats.getStrength();
        boolean isCritical = false;
        double critChance = attackerStats.getCritChance() / 100.0;
        if (Math.random() < critChance) {
            damage *= 2;
            isCritical = true;
        }

        damage = damage;

        WeaponManager weaponManager = plugin.getWeaponManager();
        if (attackerCard.getEquippedWeaponId() != null) {
            WeaponTemplate weapon = weaponManager.getTemplate(attackerCard.getEquippedWeaponId());
            if (weapon != null && weapon.getAbility() != null) {
                damage = weapon.getAbility().onAttack(attackerBeast, victimBeast, damage);
            }
        }

        HologramManager.createDamageIndicator(victim.getLocation(), damage, false);
        sendHurtAnimation(victim);

        double newTrueHealth = Math.max(0, victimBeast.getTrueCurrentHealth() - damage);
        victimBeast.setTrueCurrentHealth(newTrueHealth);

        return damage;
    }

    public static void updateDisplayName(LivingEntity entity) {

        if (!(((CraftLivingEntity) entity).getHandle() instanceof IBattleBeast)) return;

        IBattleBeast beast = (IBattleBeast) ((CraftLivingEntity) entity).getHandle();
        Card card = beast.getCard();
        if (card == null) return;

        String levelString = ChatColor.GRAY + "[Lvl " +
                BattleBeasts.getInstance().getLevelingManager().getLevelFromExperience(card.getExperience())
                + "]";

        String baseName = card.getTemplate().getDisplayName();

        double currentHealth = beast.getTrueCurrentHealth();
        double maxHealth = beast.getTrueMaxHealth();

        double healthPercent = currentHealth / maxHealth;
        ChatColor healthColor;

        if (healthPercent > 0.5) {
            healthColor = ChatColor.GREEN;
        } else if (healthPercent > 0.25) {
            healthColor = ChatColor.GOLD;
        } else {
            healthColor = ChatColor.RED;
        }

        String healthString = String.format(ChatColor.GRAY + "[" + ChatColor.RESET + "%s%.0f" + ChatColor.GRAY + "/" + ChatColor.GREEN + "%.0f" + ChatColor.GRAY + "]", healthColor, currentHealth, maxHealth);
        String finalName = String.format("%s %s %s", levelString, baseName, healthString);

        ((EntityLiving) beast).setCustomName(new ChatComponentText(finalName));
    }

    public static void sendHurtAnimation(LivingEntity victim) {
        PacketPlayOutAnimation hurtPacket = new PacketPlayOutAnimation(((CraftLivingEntity) victim).getHandle(), 1);
        for (Player p : victim.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(victim.getLocation()) < 2500) {
                ((CraftPlayer) p).getHandle().playerConnection.sendPacket(hurtPacket);
            }
        }
    }

    public static void forceHeadRotation(org.bukkit.entity.Entity entity) {

        Entity nmsEntity = ((CraftEntity) entity).getHandle();

        PacketPlayOutEntityHeadRotation headRotationPacket = new PacketPlayOutEntityHeadRotation(nmsEntity, (byte) ((nmsEntity.yaw * 256.0F) / 360.0F));

        PacketPlayOutEntityTeleport teleportPacket = new PacketPlayOutEntityTeleport(nmsEntity);

        for (Player p : entity.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(entity.getLocation()) < 2500) {
                net.minecraft.server.v1_13_R2.PlayerConnection connection = ((CraftPlayer) p).getHandle().playerConnection;
                connection.sendPacket(headRotationPacket);
                connection.sendPacket(teleportPacket);
            }
        }
    }
}
