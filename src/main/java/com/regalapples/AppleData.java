package com.regalapples;

import java.util.Optional;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Shared item/component rules for every golden apple in the mod.
 */
public final class AppleData {
    public static final ResourceKey<Enchantment> SMALL_BITE =
            ResourceKey.create(Registries.ENCHANTMENT, RegalApples.id("small_bite"));

    /**
     * Enchantment-derived "注魔：XX" buffs last 2:30. The special
     * "君临天下" buff keeps its own 5:00 duration in RegalPresenceEffect.
     */
    public static final int INFUSION_DURATION_TICKS = 3000;

    private AppleData() {
    }

    public static boolean isVanillaGoldenApple(ItemStack stack) {
        return stack.is(Items.GOLDEN_APPLE);
    }

    public static boolean isVanillaEnchantedApple(ItemStack stack) {
        return stack.is(Items.ENCHANTED_GOLDEN_APPLE);
    }

    public static boolean isRegalApple(ItemStack stack) {
        return stack.is(ModItems.REGAL_GOLDEN_APPLE.get());
    }

    public static boolean isImmortal(ItemStack stack) {
        return stack.is(ModItems.IMMORTAL_ENCHANTED_GOLDEN_APPLE.get())
                || stack.is(ModItems.IMMORTAL_REGAL_GOLDEN_APPLE.get());
    }

    public static boolean isImmortalRegal(ItemStack stack) {
        return stack.is(ModItems.IMMORTAL_REGAL_GOLDEN_APPLE.get());
    }

    public static boolean isModernEnchantedApple(ItemStack stack) {
        return stack.is(Items.ENCHANTED_GOLDEN_APPLE);
    }

    public static boolean isEnchantedApple(ItemStack stack) {
        // A normal golden apple that was enchanted at an enchanting table (or
        // by a command) is an enchanted apple for naming, curses and eating,
        // even though its item identity stays minecraft:golden_apple.
        return isVanillaEnchantedApple(stack)
                || isRegalApple(stack)
                || isImmortal(stack)
                || (isVanillaGoldenApple(stack)
                        && !EnchantmentHelper.getEnchantmentsForCrafting(stack).isEmpty());
    }

    public static boolean isApple(ItemStack stack) {
        return isVanillaGoldenApple(stack) || isEnchantedApple(stack);
    }

    public static boolean hasCurse(ItemStack stack) {
        return EnchantmentHelper.hasTag(stack, EnchantmentTags.CURSE);
    }

    public static boolean isCursedApple(ItemStack stack) {
        return isEnchantedApple(stack) && hasCurse(stack);
    }

    public static Component cursedName() {
        return Component.translatable("item.regalapples.cursed_golden_apple")
                .withStyle(ChatFormatting.DARK_RED);
    }

    public static Component displayName(ItemStack stack) {
        return isCursedApple(stack) ? cursedName() : stack.getHoverName();
    }

    /**
     * The Small Bite enchantment is the sole source of apple durability.
     * Its max durability is level + 1 (I = 2 points ... V = 6 points).
     */
    public static int smallBiteLevel(ItemStack stack) {
        return enchantmentLevel(stack, SMALL_BITE);
    }

    public static boolean hasSmallBite(ItemStack stack) {
        return smallBiteLevel(stack) > 0;
    }

    public static boolean isDurableApple(ItemStack stack) {
        return !isImmortal(stack) && hasSmallBite(stack);
    }

    public static int maxDurability(ItemStack stack) {
        return isDurableApple(stack) ? Math.max(1, smallBiteLevel(stack) + 1) : 0;
    }

    public static int enchantmentLevel(ItemStack stack, ResourceKey<Enchantment> key) {
        ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        for (var entry : enchantments.entrySet()) {
            if (entry.getKey().is(key)) {
                return entry.getIntValue();
            }
        }
        return 0;
    }

    public static int enchantmentLevel(ItemStack stack, Holder<Enchantment> holder) {
        return EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(holder);
    }

    /**
     * Rebuilds the vanilla durability components from the Small Bite level.
     * An immortal apple never carries durability.
     */
    public static void syncDurability(ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }

        if (isImmortal(stack)) {
            removeComponents(stack, SMALL_BITE);
            clearDurabilityComponents(stack);
            return;
        }

        int level = smallBiteLevel(stack);
        if (level > 0) {
            int max = level + 1;
            stack.set(DataComponents.MAX_DAMAGE, max);
            stack.set(DataComponents.MAX_STACK_SIZE, 1);
            int damage = stack.getOrDefault(DataComponents.DAMAGE, 0);
            stack.set(DataComponents.DAMAGE, clamp(damage, 0, max - 1));
        } else {
            clearDurabilityComponents(stack);
        }
    }

    private static void clearDurabilityComponents(ItemStack stack) {
        stack.remove(DataComponents.MAX_DAMAGE);
        stack.remove(DataComponents.DAMAGE);
        // Removing the component fallback lets vanilla golden apples stack again.
        // Vanilla enchanted golden apples are capped at one by the ItemStack mixin.
        stack.remove(DataComponents.MAX_STACK_SIZE);
    }

    public static void removeComponents(ItemStack stack, ResourceKey<Enchantment> key) {
        EnchantmentHelper.updateEnchantments(stack, mutable ->
                mutable.removeIf(holder -> holder.is(key)));
    }

    public static ItemStack makeImmortal(ItemStack base) {
        if (!isModernEnchantedApple(base) && !isRegalApple(base)) {
            return ItemStack.EMPTY;
        }

        boolean regal = isRegalApple(base);
        ItemStack result = new ItemStack(regal
                ? ModItems.IMMORTAL_REGAL_GOLDEN_APPLE.get()
                : ModItems.IMMORTAL_ENCHANTED_GOLDEN_APPLE.get());
        ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(base);
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(enchantments);
        mutable.removeIf(holder -> holder.is(SMALL_BITE));
        EnchantmentHelper.setEnchantments(result, mutable.toImmutable());
        syncDurability(result);
        return result;
    }

    public static int barWidth(ItemStack stack) {
        int max = maxDurability(stack);
        if (max <= 0) {
            return 0;
        }
        int damage = clamp(stack.getDamageValue(), 0, max);
        return clamp((int) Math.round(13.0f - damage * 13.0f / max), 0, 13);
    }

    public static int barColor(ItemStack stack) {
        int max = maxDurability(stack);
        if (max <= 0) {
            return 0xFFFFFF;
        }
        float health = Math.max(0.0f, (max - clamp(stack.getDamageValue(), 0, max)) / (float) max);
        return Mth.hsvToRgb(health / 3.0f, 1.0f, 1.0f);
    }

    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static boolean barVisible(ItemStack stack) {
        return isDurableApple(stack) && stack.getDamageValue() > 0;
    }

    public static Optional<Holder<Enchantment>> findEnchantment(ItemStack stack, ResourceKey<Enchantment> key) {
        for (Holder<Enchantment> holder : EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet()) {
            if (holder.is(key)) {
                return Optional.of(holder);
            }
        }
        return Optional.empty();
    }
}
