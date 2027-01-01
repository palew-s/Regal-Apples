package com.regalapples;

import java.util.function.Consumer;

import org.apache.commons.lang3.mutable.MutableFloat;
import org.jspecify.annotations.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentTarget;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Virtual-level-merge implementations for Looting, Fire Aspect, Sweeping Edge,
 * Knockback, Power and Punch.
 *
 * <p>The infusion does not apply a second, separate enchantment effect. The
 * real enchantment level on the weapon and the infusion level are added into
 * one effective level, and that merged level is fed through the same vanilla
 * logic exactly once. For effects that are not linear in their argument (Power
 * and the sweeping ratio) the helper computes the difference between the merged
 * effect and the effect vanilla already applied, so the result is still exactly
 * the merged level.</p>
 */
public final class VirtualEnchantments {
    private VirtualEnchantments() {
    }

    /**
     * Looting is read through {@link EnchantmentHelper#getEnchantmentLevel} by
     * mob loot tables. Add the infusion to the equipment-derived level there.
     */
    public static int withLootingInfusion(Holder<Enchantment> enchantment, LivingEntity entity, int original) {
        if (!enchantment.is(Enchantments.LOOTING)) {
            return original;
        }
        int infusion = InfusionEffects.level(entity, Enchantments.LOOTING);
        return infusion > 0 ? original + infusion : original;
    }

    /**
     * The attacker's equipment drop chance is processed through a separate
     * equipment iteration instead of {@code getEnchantmentLevel}. Looting's
     * equipment-drop effect is additive, so an extra visit at the infusion level
     * is exactly the missing part of the merged level.
     */
    public static void addLootingInfusionToEquipmentIteration(
            LivingEntity owner, EnchantmentHelper.EnchantmentInSlotVisitor visitor) {
        if (!(owner.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        int infusion = InfusionEffects.level(owner, Enchantments.LOOTING);
        if (infusion <= 0) {
            return;
        }

        Holder<Enchantment> looting = lookup(serverLevel, Enchantments.LOOTING);
        visitor.accept(looting, infusion,
                new EnchantedItemInUse(owner.getMainHandItem(), EquipmentSlot.MAINHAND, owner));
    }

    /**
     * Entity-aware enchantment iterations (equipment attributes, location
     * effects, post-attack victim effects, projectile post-attack effects) can
     * substitute the merged level directly. This is used for the enchantments
     * whose vanilla effect is driven by those iterations: Lunge, Wind Burst,
     * Thorns, Soul Speed and Frost Walker.
     */
    public static boolean shouldMergeEntityIteration(LivingEntity owner) {
        if (!(owner.level() instanceof ServerLevel)) {
            return false;
        }
        return InfusionEffects.level(owner, Enchantments.LUNGE) > 0
                || InfusionEffects.level(owner, Enchantments.WIND_BURST) > 0
                || InfusionEffects.level(owner, Enchantments.THORNS) > 0
                || InfusionEffects.level(owner, Enchantments.SOUL_SPEED) > 0
                || InfusionEffects.level(owner, Enchantments.FROST_WALKER) > 0;
    }

    public static void runMergedEntityIteration(
            ItemStack piece, EquipmentSlot slot, LivingEntity owner,
            EnchantmentHelper.EnchantmentInSlotVisitor visitor) {
        Registry<Enchantment> registry = owner.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        // An empty slot still receives infusion-only visits (for example Thorns
        // on an empty chest slot), so do not return early for empty items.
        ItemEnchantments enchantments = piece.isEmpty()
                ? ItemEnchantments.EMPTY
                : piece.getAllEnchantments(registry);
        EnchantedItemInUse item = new EnchantedItemInUse(piece, slot, owner);

        for (var entry : enchantments.entrySet()) {
            Holder<Enchantment> enchantment = entry.getKey();
            if (!enchantment.value().matchingSlot(slot)) {
                continue;
            }
            int effective = mergedEntityLevel(enchantment, owner, entry.getIntValue());
            visitor.accept(enchantment, effective, item);
        }

        visitMissingInfusion(registry, enchantments, Enchantments.LUNGE, slot, owner, visitor, item);
        visitMissingInfusion(registry, enchantments, Enchantments.WIND_BURST, slot, owner, visitor, item);
        visitMissingInfusion(registry, enchantments, Enchantments.THORNS, slot, owner, visitor, item);
        visitMissingInfusion(registry, enchantments, Enchantments.SOUL_SPEED, slot, owner, visitor, item);
        visitMissingInfusion(registry, enchantments, Enchantments.FROST_WALKER, slot, owner, visitor, item);
    }

    private static int mergedEntityLevel(Holder<Enchantment> enchantment, LivingEntity owner, int actual) {
        int infusion = 0;
        if (enchantment.is(Enchantments.LUNGE)) {
            infusion = InfusionEffects.level(owner, Enchantments.LUNGE);
        } else if (enchantment.is(Enchantments.WIND_BURST)) {
            infusion = InfusionEffects.level(owner, Enchantments.WIND_BURST);
        } else if (enchantment.is(Enchantments.THORNS)) {
            infusion = InfusionEffects.level(owner, Enchantments.THORNS);
        } else if (enchantment.is(Enchantments.SOUL_SPEED)) {
            infusion = InfusionEffects.level(owner, Enchantments.SOUL_SPEED);
        } else if (enchantment.is(Enchantments.FROST_WALKER)) {
            infusion = InfusionEffects.level(owner, Enchantments.FROST_WALKER);
        }
        return actual + infusion;
    }

    private static void visitMissingInfusion(
            Registry<Enchantment> registry, ItemEnchantments existing, ResourceKey<Enchantment> key,
            EquipmentSlot slot, LivingEntity owner,
            EnchantmentHelper.EnchantmentInSlotVisitor visitor, EnchantedItemInUse item) {
        int infusion = InfusionEffects.level(owner, key);
        if (infusion <= 0) {
            return;
        }

        Holder<Enchantment> enchantment = registry.getOrThrow(key);
        if (existing.getLevel(enchantment) > 0 || !enchantment.value().matchingSlot(slot)) {
            return;
        }
        if (enchantment.is(Enchantments.THORNS)) {
            // Thorns accepts every slot. Without an actual Thorns piece, visit
            // it once on the chest slot so the effect is not applied per slot.
            if (slot != EquipmentSlot.CHEST || hasEquipmentEnchantment(owner, enchantment)) {
                return;
            }
        }
        if (enchantment.is(Enchantments.LUNGE) && slot != EquipmentSlot.MAINHAND) {
            // Lunge is a "hand" enchantment. Its post-piercing-attack effects
            // only ever run for the main hand, so the infusion-only visit must
            // not be repeated on the off hand during an equipment iteration.
            return;
        }
        visitor.accept(enchantment, infusion, item);
    }

    private static boolean hasEquipmentEnchantment(LivingEntity owner, Holder<Enchantment> enchantment) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (EnchantmentHelper.getItemEnchantmentLevel(enchantment, owner.getItemBySlot(slot)) > 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * Efficiency is quadratic: f(level) = level^2 + 1. Add only the difference
     * between the merged and real contributions to the live attribute value.
     */
    public static double mergedEfficiency(Player player, double current) {
        int infusion = InfusionEffects.level(player, Enchantments.EFFICIENCY);
        if (infusion <= 0) {
            return current;
        }
        Holder<Enchantment> efficiency = lookup(player, Enchantments.EFFICIENCY);
        int actual = EnchantmentHelper.getItemEnchantmentLevel(efficiency, player.getMainHandItem());
        double actualBonus = actual > 0 ? (double) actual * actual + 1.0 : 0.0;
        int merged = actual + infusion;
        double mergedBonus = (double) merged * merged + 1.0;
        return current - actualBonus + mergedBonus;
    }

    /** Respiration's oxygen bonus is linear, one point per level. */
    public static double mergedOxygenBonus(LivingEntity entity, double current) {
        int infusion = InfusionEffects.level(entity, Enchantments.RESPIRATION);
        return infusion > 0 ? current + infusion : current;
    }

    /** Swift Sneak's attribute bonus is linear: 0.15 per level. */
    public static double mergedSneakingSpeed(Player player, double current) {
        int infusion = InfusionEffects.level(player, Enchantments.SWIFT_SNEAK);
        return infusion > 0 ? current + 0.15 * infusion : current;
    }

    /** Depth Strider's contribution is min(level / 3, 1). */
    public static double mergedWaterMovement(LivingEntity entity, double current) {
        int infusion = InfusionEffects.level(entity, Enchantments.DEPTH_STRIDER);
        if (infusion <= 0) {
            return current;
        }
        Holder<Enchantment> depthStrider = lookup(entity, Enchantments.DEPTH_STRIDER);
        int actual = EnchantmentHelper.getItemEnchantmentLevel(
                depthStrider, entity.getItemBySlot(EquipmentSlot.FEET));
        double actualPart = Math.min(actual / 3.0, 1.0);
        double mergedPart = Math.min((actual + infusion) / 3.0, 1.0);
        return current - actualPart + mergedPart;
    }

    /**
     * Aqua Affinity overlaps the vanilla effect: Presence of the infusion is
     * enough to reach the vanilla value (1.0), without adding another level or
     * stacking another +4 modifier if the helmet already has Aqua Affinity.
     */
    public static double mergedAquaSubmergedMining(LivingEntity entity, double current) {
        return InfusionEffects.level(entity, Enchantments.AQUA_AFFINITY) > 0
                ? Math.max(current, 1.0)
                : current;
    }

    /**
     * Soul Speed's attribute effects are location-based. They are added with the
     * merged level by {@link #runMergedEntityIteration}, but the vanilla
     * location tracker only applies attributes when an effect first becomes
     * active. Clear the tracker and its attribute modifiers whenever the merged
     * level changes, so the next tick activates it again at the merged level.
     */
    public static void clearSoulSpeedLocation(LivingEntity entity) {
        Holder<Enchantment> soulSpeed = lookup(entity, Enchantments.SOUL_SPEED);
        entity.activeLocationDependentEnchantments(EquipmentSlot.FEET).remove(soulSpeed.value());
        removeEnchantmentModifier(entity, Attributes.MOVEMENT_SPEED);
        removeEnchantmentModifier(entity, Attributes.MOVEMENT_EFFICIENCY);
    }

    public static void reapplyLocationEffects(LivingEntity entity) {
        if (entity.isAlive() && entity.level() instanceof ServerLevel serverLevel) {
            EnchantmentHelper.runLocationChangedEffects(serverLevel, entity);
        }
    }

    public static void refreshSoulSpeedLocation(LivingEntity entity) {
        clearSoulSpeedLocation(entity);
        reapplyLocationEffects(entity);
    }

    public static void clearLocationEffect(LivingEntity entity, ResourceKey<Enchantment> key) {
        Holder<Enchantment> enchantment = lookup(entity, key);
        entity.activeLocationDependentEnchantments(EquipmentSlot.FEET).remove(enchantment.value());
    }

    private static void removeEnchantmentModifier(LivingEntity entity, Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        // EnchantmentAttributeEffect suffixes every modifier id with "/<slot>"
        // (for example "minecraft:enchantment.soul_speed/feet"), so remove all
        // ids that belong to the soul speed effect rather than only the bare id.
        java.util.List<Identifier> ids = new java.util.ArrayList<>();
        for (var modifier : instance.getModifiers()) {
            Identifier id = modifier.id();
            if (id.getNamespace().equals("minecraft")
                    && (id.getPath().equals("enchantment.soul_speed")
                            || id.getPath().startsWith("enchantment.soul_speed/"))) {
                ids.add(id);
            }
        }
        for (Identifier id : ids) {
            instance.removeModifier(id);
        }
    }

    public static int extraProjectileCount(
            ServerLevel level, ItemStack weapon, Entity shooter, Holder<Enchantment> multishot,
            int actualLevel, int infusionLevel) {
        if (infusionLevel <= 0) {
            return 0;
        }
        MutableFloat merged = new MutableFloat(0.0f);
        multishot.value().modifyProjectileCount(level, actualLevel + infusionLevel, weapon, shooter, merged);
        int extra = merged.intValue();
        if (actualLevel > 0) {
            MutableFloat vanilla = new MutableFloat(0.0f);
            multishot.value().modifyProjectileCount(level, actualLevel, weapon, shooter, vanilla);
            extra -= vanilla.intValue();
        }
        return extra;
    }

    public static float extraProjectileSpread(
            ServerLevel level, ItemStack weapon, Entity shooter, Holder<Enchantment> multishot,
            int actualLevel, int infusionLevel) {
        if (infusionLevel <= 0) {
            return 0.0f;
        }
        MutableFloat merged = new MutableFloat(0.0f);
        multishot.value().modifyProjectileSpread(level, actualLevel + infusionLevel, weapon, shooter, merged);
        float extra = merged.floatValue();
        if (actualLevel > 0) {
            MutableFloat vanilla = new MutableFloat(0.0f);
            multishot.value().modifyProjectileSpread(level, actualLevel, weapon, shooter, vanilla);
            extra -= vanilla.floatValue();
        }
        return extra;
    }

    public static float extraCrossbowChargeTime(
            ItemStack crossbow, LivingEntity holder, Holder<Enchantment> quickCharge,
            int actualLevel, int infusionLevel) {
        if (infusionLevel <= 0) {
            return 0.0f;
        }
        MutableFloat merged = new MutableFloat(0.0f);
        quickCharge.value().modifyCrossbowChargeTime(holder.getRandom(), actualLevel + infusionLevel, merged);
        float extra = merged.floatValue();
        if (actualLevel > 0) {
            MutableFloat vanilla = new MutableFloat(0.0f);
            quickCharge.value().modifyCrossbowChargeTime(holder.getRandom(), actualLevel, vanilla);
            extra -= vanilla.floatValue();
        }
        return extra;
    }

    public static float extraDamage(
            ServerLevel level, ItemStack itemStack, Entity victim, DamageSource source,
            Holder<Enchantment> enchantment, int actualLevel, int infusionLevel) {
        if (infusionLevel <= 0) {
            return 0.0f;
        }

        MutableFloat merged = new MutableFloat(0.0f);
        enchantment.value().modifyDamage(level, actualLevel + infusionLevel, itemStack, victim, source, merged);
        float extra = merged.floatValue();

        if (actualLevel > 0) {
            MutableFloat vanilla = new MutableFloat(0.0f);
            enchantment.value().modifyDamage(level, actualLevel, itemStack, victim, source, vanilla);
            extra -= vanilla.floatValue();
        }
        return extra;
    }

    public static float extraKnockback(
            ServerLevel level, ItemStack itemStack, Entity victim, DamageSource source,
            Holder<Enchantment> enchantment, int actualLevel, int infusionLevel) {
        if (infusionLevel <= 0) {
            return 0.0f;
        }

        MutableFloat merged = new MutableFloat(0.0f);
        enchantment.value().modifyKnockback(level, actualLevel + infusionLevel, itemStack, victim, source, merged);
        float extra = merged.floatValue();

        if (actualLevel > 0) {
            MutableFloat vanilla = new MutableFloat(0.0f);
            enchantment.value().modifyKnockback(level, actualLevel, itemStack, victim, source, vanilla);
            extra -= vanilla.floatValue();
        }
        return extra;
    }

    /**
     * Lure's fishing-time reduction is linear in the level. Vanilla has already
     * computed the real rod level when EnchantmentHelper#getFishingTimeReduction
     * returns; add only the difference up to the merged level.
     */
    public static float extraFishingTimeReduction(
            ServerLevel level, ItemStack rod, Entity fisher, int actualLevel, int infusionLevel) {
        if (infusionLevel <= 0) {
            return 0.0f;
        }
        Holder<Enchantment> lure = lookup(level, Enchantments.LURE);
        MutableFloat merged = new MutableFloat(0.0f);
        lure.value().modifyFishingTimeReduction(level, actualLevel + infusionLevel, rod, fisher, merged);
        float extra = merged.floatValue();
        if (actualLevel > 0) {
            MutableFloat vanilla = new MutableFloat(0.0f);
            lure.value().modifyFishingTimeReduction(level, actualLevel, rod, fisher, vanilla);
            extra -= vanilla.floatValue();
        }
        return extra;
    }

    /**
     * Fire Aspect's ignite duration is not additive, so an extra application at
     * the infusion level would give max(actual, infusion) instead of
     * actual + infusion. Apply the enchantment's own post-attack effect once at
     * the merged level after vanilla's post-attack pass. Ignite only raises the
     * fire timer, so this composes with vanilla's actual-level application.
     */
    public static void applyMergedFireAspect(
            ServerLevel level, Entity victim, DamageSource source, @Nullable ItemStack itemStack) {
        if (itemStack == null || !(source.getEntity() instanceof LivingEntity attacker)) {
            return;
        }
        int infusion = InfusionEffects.level(attacker, Enchantments.FIRE_ASPECT);
        if (infusion <= 0) {
            return;
        }

        Holder<Enchantment> fireAspect = lookup(level, Enchantments.FIRE_ASPECT);
        int actual = EnchantmentHelper.getItemEnchantmentLevel(fireAspect, itemStack);
        EnchantedItemInUse item = new EnchantedItemInUse(itemStack, EquipmentSlot.MAINHAND, attacker);
        fireAspect.value().doPostAttack(
                level, actual + infusion, item, EnchantmentTarget.ATTACKER, victim, source);
    }

    /**
     * Sweeping Edge's attribute effect is fractional rather than linear. Replace
     * only the enchantment's own contribution in the live attribute value:
     * other attribute modifiers are preserved, and the merged contribution is
     * the vanilla ratio for {@code actual + infusion}.
     */
    public static double mergedSweepingRatio(Player player, double currentAttribute) {
        int infusion = InfusionEffects.level(player, Enchantments.SWEEPING_EDGE);
        if (infusion <= 0) {
            return currentAttribute;
        }

        Holder<Enchantment> sweeping = player.level().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SWEEPING_EDGE);
        int actual = EnchantmentHelper.getItemEnchantmentLevel(sweeping, player.getMainHandItem());
        double actualRatio = actual > 0 ? (double) actual / (actual + 1) : 0.0;
        int merged = actual + infusion;
        double mergedRatio = (double) merged / (merged + 1);
        return currentAttribute - actualRatio + mergedRatio;
    }

    /**
     * Flame's projectile effect is level-independent (100 ticks), but applying
     * it at the merged level keeps the behavior correct if the effect data is
     * ever changed. Applied to arrows only; tridents are not fire arrows.
     */
    public static void applyFlameInfusion(
            ServerLevel level, ItemStack weapon, Projectile projectile, Consumer<ItemStack> onBreak) {
        if (!(projectile instanceof AbstractArrow) || projectile instanceof ThrownTrident) {
            return;
        }
        if (!(projectile.getOwner() instanceof LivingEntity owner)) {
            return;
        }
        int infusion = InfusionEffects.level(owner, Enchantments.FLAME);
        if (infusion <= 0) {
            return;
        }

        Holder<Enchantment> flame = lookup(level, Enchantments.FLAME);
        int actual = EnchantmentHelper.getItemEnchantmentLevel(flame, weapon);
        EnchantedItemInUse item = new EnchantedItemInUse(weapon, null, owner, onBreak);
        flame.value().onProjectileSpawned(level, actual + infusion, item, projectile);
    }

    private static Holder<Enchantment> lookup(LivingEntity entity, ResourceKey<Enchantment> key) {
        return entity.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    private static Holder<Enchantment> lookup(ServerLevel level, ResourceKey<Enchantment> key) {
        return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }
}
