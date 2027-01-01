package com.regalapples;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Converts enchantments on a golden apple into "注魔：XX" effects.
 *
 * <p>Every application removes the old effect of the same type first. This
 * gives the documented "later apple replaces the older buff" rule instead of
 * vanilla's hidden-effect/amplifier-merging behaviour.</p>
 */
public final class InfusionService {
    private InfusionService() {
    }

    public static void applyFromApple(LivingEntity entity, ItemStack apple, boolean smallBite) {
        for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(apple).entrySet()) {
            Holder<Enchantment> enchantment = entry.getKey();
            int level = entry.getIntValue();
            if (level <= 0 || enchantment.is(AppleData.SMALL_BITE)) {
                continue;
            }
            // With Small Bite these two enchantments work on the apple itself.
            if (smallBite && (enchantment.is(Enchantments.MENDING) || enchantment.is(Enchantments.UNBREAKING))) {
                continue;
            }
            apply(entity, enchantment, level);
        }
    }

    public static void apply(LivingEntity entity, Holder<Enchantment> enchantment, int level) {
        boolean curse = enchantment.is(Enchantments.BINDING_CURSE)
                || enchantment.is(Enchantments.VANISHING_CURSE);
        if (curse) {
            level = 1;
        }

        DeferredHolder<MobEffect, MobEffect> effect = InfusionEffects.forEnchantment(enchantment);
        int duration = curse ? MobEffectInstance.INFINITE_DURATION : AppleData.INFUSION_DURATION_TICKS;
        int amplifier = Math.max(0, Math.min(level, 255) - 1);

        // "后上顶替": remove first even when the amplifier/duration would be lower.
        entity.removeEffect(effect);
        entity.addEffect(new MobEffectInstance(effect, duration, amplifier));
    }

    public static void applyRegalPresence(LivingEntity entity) {
        entity.removeEffect(InfusionEffects.REGAL_PRESENCE);
        entity.addEffect(new MobEffectInstance(
                InfusionEffects.REGAL_PRESENCE, RegalPresenceEffect.FULL_DURATION, 0));
    }

    public static boolean hasBindingCurse(LivingEntity entity) {
        return InfusionEffects.has(entity, Enchantments.BINDING_CURSE);
    }

    public static boolean hasVanishingCurse(LivingEntity entity) {
        return InfusionEffects.has(entity, Enchantments.VANISHING_CURSE);
    }

    public static boolean hasBothCurses(LivingEntity entity) {
        return hasBindingCurse(entity) && hasVanishingCurse(entity);
    }

    public static void removeCurseEffects(LivingEntity entity) {
        entity.removeEffect(InfusionEffects.byKey(Enchantments.BINDING_CURSE));
        entity.removeEffect(InfusionEffects.byKey(Enchantments.VANISHING_CURSE));
    }
}
