package com.regalapples;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Enchantment merge rules used by the 8-apple recipe and the anvil.
 */
public final class AppleEnchantments {
    private AppleEnchantments() {
    }

    /**
     * Recipe rule: inherit every enchantment from the eight apples. For each
     * enchantment the highest level wins; when the highest level appears more
     * than once it is increased by one, capped by the enchantment's max level.
     */
    public static ItemEnchantments mergeRecipe(CraftingInput input) {
        Map<Holder<Enchantment>, Integer> highest = new HashMap<>();
        Map<Holder<Enchantment>, Integer> highestCount = new HashMap<>();

        for (int y = 0; y < input.height(); y++) {
            for (int x = 0; x < input.width(); x++) {
                ItemStack stack = input.getItem(x, y);
                if (stack.isEmpty() || stack.is(ModItems.SEALED_FRUIT.get())) {
                    continue;
                }
                for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
                    Holder<Enchantment> holder = entry.getKey();
                    int level = Math.min(entry.getIntValue(), holder.value().getMaxLevel());
                    int current = highest.getOrDefault(holder, 0);
                    if (level > current) {
                        highest.put(holder, level);
                        highestCount.put(holder, 1);
                    } else if (level == current) {
                        highestCount.merge(holder, 1, Integer::sum);
                    }
                }
            }
        }

        ItemEnchantments.Mutable result = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        for (var entry : highest.entrySet()) {
            Holder<Enchantment> holder = entry.getKey();
            int level = entry.getValue() + (highestCount.getOrDefault(holder, 0) > 1 ? 1 : 0);
            result.set(holder, Math.min(level, holder.value().getMaxLevel()));
        }
        return result.toImmutable();
    }

    /**
     * Anvil rule for one enchantment on a golden apple: equal levels add one,
     * otherwise take the higher level, then clamp to the enchantment's maximum.
     *
     * <p>Golden apples are deliberately exempt from vanilla's mutual-exclusion
     * rules. Sharpness, Smite and Bane of Arthropods — and every other normally
     * conflicting pair — can coexist on the same apple.</p>
     *
     * @return the resulting level
     */
    public static int mergeForAnvil(ItemEnchantments.Mutable current, Holder<Enchantment> holder, int incomingLevel) {
        int currentLevel = current.getLevel(holder);
        int level = currentLevel == incomingLevel
                ? incomingLevel + 1
                : Math.max(incomingLevel, currentLevel);
        level = Math.min(level, holder.value().getMaxLevel());
        current.set(holder, level);
        return level;
    }
}
