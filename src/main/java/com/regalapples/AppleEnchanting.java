package com.regalapples;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandom;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

/**
 * Enchanting-table behavior for the golden apple family.
 *
 * <p>Golden apples ignore the usual supported/primary item sets, can accept
 * every loaded enchantment (including treasure and curses), ignore mutual
 * exclusivity between enchantments, and may be re-enchanted after they already
 * carry enchantments. Only the vanilla level/cost weighting is preserved.</p>
 */
public final class AppleEnchanting {
    /**
     * High enchantability gives the table enough power to reach the cost range
     * of every enchantment, including the expensive treasure enchantments.
     */
    public static final int ENCHANTMENT_VALUE = 30;

    private AppleEnchanting() {
    }

    public static boolean isGoldenApple(ItemStack stack) {
        return AppleData.isApple(stack);
    }

    /**
     * Mirrors {@code EnchantmentHelper.selectEnchantment} for golden apples:
     * no primary-item filter and no compatibility filtering between the rolled
     * enchantments.
     */
    public static List<EnchantmentInstance> selectEnchantment(
            RandomSource random, ItemStack stack, int enchantmentCost, Registry<Enchantment> registry) {
        List<EnchantmentInstance> results = new ArrayList<>();
        Enchantable enchantable = stack.get(DataComponents.ENCHANTABLE);
        if (enchantable == null) {
            return results;
        }

        int cost = enchantmentCost + 1
                + random.nextInt(enchantable.value() / 4 + 1)
                + random.nextInt(enchantable.value() / 4 + 1);
        float randomSpan = (random.nextFloat() + random.nextFloat() - 1.0F) * 0.15F;
        cost = Math.max(1, Math.round(cost + cost * randomSpan));

        final int availableCost = cost;
        List<EnchantmentInstance> candidates = new ArrayList<>();
        registry.listElements().forEach(holder -> {
            Enchantment enchantment = holder.value();
            for (int level = enchantment.getMaxLevel(); level >= enchantment.getMinLevel(); level--) {
                if (availableCost >= enchantment.getMinCost(level) && availableCost <= enchantment.getMaxCost(level)) {
                    candidates.add(new EnchantmentInstance(holder, level));
                    break;
                }
            }
        });

        if (candidates.isEmpty()) {
            return results;
        }

        WeightedRandom.getRandomItem(random, candidates, EnchantmentInstance::weight).ifPresent(results::add);

        while (random.nextInt(50) <= cost) {
            // Deliberately no filterCompatibleEnchantments call: Sharpness,
            // Smite and Bane of Arthropods may all be rolled onto one apple.
            if (candidates.isEmpty()) {
                break;
            }
            WeightedRandom.getRandomItem(random, candidates, EnchantmentInstance::weight).ifPresent(results::add);
            cost /= 2;
        }

        return results;
    }
}
