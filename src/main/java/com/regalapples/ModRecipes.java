package com.regalapples;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, RegalApples.MODID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AppleFusionRecipe>> APPLE_FUSION =
            SERIALIZERS.register("apple_fusion", () -> {
                AppleFusionRecipe recipe = new AppleFusionRecipe();
                return new RecipeSerializer<>(MapCodec.unit(recipe), StreamCodec.unit(recipe));
            });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ImmortalAppleRecipe>> IMMORTAL_APPLE =
            SERIALIZERS.register("immortal_apple", () -> {
                ImmortalAppleRecipe recipe = new ImmortalAppleRecipe();
                return new RecipeSerializer<>(MapCodec.unit(recipe), StreamCodec.unit(recipe));
            });

    private ModRecipes() {
    }
}
