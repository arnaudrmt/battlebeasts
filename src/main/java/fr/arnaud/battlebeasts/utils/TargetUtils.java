package fr.arnaud.battlebeasts.utils;

import net.minecraft.server.v1_13_R2.EntityInsentient;
import net.minecraft.server.v1_13_R2.EntityLiving;
import org.bukkit.Location;
import org.bukkit.craftbukkit.v1_13_R2.entity.CraftLivingEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;

import java.util.Comparator;
import java.util.List;

public class TargetUtils {

    public static LivingEntity findClosest(List<? extends Entity> potentialTargets, LivingEntity mob) {

        if (potentialTargets == null || potentialTargets.isEmpty()) return null;
        final Vector mobPos = mob.getLocation().toVector();

        return potentialTargets.stream()
                .filter(e -> e instanceof LivingEntity && e.isValid())
                .map(e -> (LivingEntity) e)
                .min(Comparator.comparingDouble(
                        e -> e.getLocation().toVector().distanceSquared(mobPos)))
                .orElse(null);
    }

    public static EntityLiving findClosest(List<? extends Entity> enemies, EntityInsentient mob) {
        if (enemies == null || enemies.isEmpty()) return null;

        return enemies.stream()
                .filter(e -> e instanceof LivingEntity && !e.isDead())
                .map(e -> ((CraftLivingEntity) e).getHandle())
                .min(Comparator.comparingDouble(mob::h))
                .orElse(null);
    }

    public static LivingEntity findFurthest(List<? extends Entity> potentialTargets, LivingEntity mob) {

        if (potentialTargets == null || potentialTargets.isEmpty()) return null;
        final Vector mobPos = mob.getLocation().toVector();

        return potentialTargets.stream()
                .filter(e -> e instanceof LivingEntity && e.isValid())
                .map(e -> (LivingEntity) e)
                .max(Comparator.comparingDouble(
                        e -> e.getLocation().toVector().distanceSquared(mobPos)))
                .orElse(null);
    }

    public static Entity findLowestHealth(List<? extends Entity> potentialTargets) {
        if (potentialTargets == null || potentialTargets.isEmpty()) return null;

        return potentialTargets.stream()
                .filter(e -> e instanceof LivingEntity && e.isValid())
                .map(e -> (LivingEntity) e)
                .min(Comparator.comparingDouble(LivingEntity::getHealth))
                .orElse(null);
    }

    public static Entity findHighestHealth(List<? extends Entity> potentialTargets) {
        if (potentialTargets == null || potentialTargets.isEmpty()) return null;

        return potentialTargets.stream()
                .filter(e -> e instanceof LivingEntity && e.isValid())
                .map(e -> (LivingEntity) e)
                .max(Comparator.comparingDouble(LivingEntity::getHealth))
                .orElse(null);
    }

    public static void lookAt(Location location, LivingEntity mob) {
        Vector direction = location.toVector().subtract(mob.getEyeLocation().toVector()).normalize();
        Location loc = mob.getLocation();
        loc.setDirection(direction);
        mob.teleport(loc);
    }
}
