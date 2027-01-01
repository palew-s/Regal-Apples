package com.regalapples;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * 3x3 recipe: any enchanted golden apple in the centre, eight Immortal Souls
 * around it. The centre apple's enchantments are inherited, except Small Bite.
 *
 * <p>Both the modern vanilla apple and the Ancient Golden Apple are accepted;
 * the result is the matching Immortal Golden Apple variant.</p>
 */
public class ImmortalAppleRecipe extends CustomRecipe {
    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (input.width() != 3 || input.height() != 3) {
            return false;
        }
        ItemStack center = input.getItem(1, 1);
        if (!center.is(Items.ENCHANTED_GOLDEN_APPLE) && !center.is(ModItems.REGAL_GOLDEN_APPLE.get())) {
            return false;
        }
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                if (x == 1 && y == 1) {
                    continue;
                }
                if (!input.getItem(x, y).is(ModItems.IMMORTAL_SOUL.get())) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return AppleData.makeImmortal(input.getItem(1, 1));
    }

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return ModRecipes.IMMORTAL_APPLE.get();
    }
}
