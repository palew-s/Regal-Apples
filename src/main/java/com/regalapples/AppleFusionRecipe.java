package com.regalapples;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;

/**
 * 3x3 recipe: sealed fruit in the centre, eight vanilla enchanted golden apples
 * around it. The custom assemble step is required because the eight apples can
 * carry different enchantments.
 */
public class AppleFusionRecipe extends CustomRecipe {
    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (input.width() != 3 || input.height() != 3) {
            return false;
        }
        if (!input.getItem(1, 1).is(ModItems.SEALED_FRUIT.get())) {
            return false;
        }
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                if (x == 1 && y == 1) {
                    continue;
                }
                if (!input.getItem(x, y).is(Items.ENCHANTED_GOLDEN_APPLE)) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack result = new ItemStack(ModItems.REGAL_GOLDEN_APPLE.get());
        EnchantmentHelper.setEnchantments(result, AppleEnchantments.mergeRecipe(input));
        AppleData.syncDurability(result);
        return result;
    }

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return ModRecipes.APPLE_FUSION.get();
    }
}
