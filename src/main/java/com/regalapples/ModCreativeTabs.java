package com.regalapples;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's own creative inventory tab. All Regal Apples items live here
 * instead of being injected into the vanilla ingredient/food tabs.
 */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RegalApples.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> REGAL_APPLES =
            CREATIVE_MODE_TABS.register("regalapples", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.regalapples"))
                    .icon(() -> new ItemStack(ModItems.REGAL_GOLDEN_APPLE.get()))
                    .withTabsBefore(CreativeModeTabs.FOOD_AND_DRINKS)
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.REGAL_GOLDEN_APPLE.get());
                        output.accept(ModItems.IMMORTAL_ENCHANTED_GOLDEN_APPLE.get());
                        output.accept(ModItems.IMMORTAL_REGAL_GOLDEN_APPLE.get());
                        output.accept(ModItems.SEALED_FRUIT.get());
                        output.accept(ModItems.IMMORTAL_SOUL.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }
}
