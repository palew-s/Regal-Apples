package com.regalapples;

import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.Consumable;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RegalApples.MODID);

    /** Non-edible crafting catalyst. */
    public static final DeferredItem<Item> SEALED_FRUIT = ITEMS.registerSimpleItem(
            "sealed_fruit", properties -> properties.stacksTo(64));

    /**
     * Crafting material for Immortal Golden Apples. Its acquisition path is
     * intentionally left for a later update; it is currently obtainable from
     * the mod's own creative tab.
     */
    public static final DeferredItem<ImmortalSoulItem> IMMORTAL_SOUL = ITEMS.registerItem(
            "immortal_soul",
            properties -> new ImmortalSoulItem(properties
                    .stacksTo(64)
                    .rarity(Rarity.EPIC)
                    .fireResistant()
                    .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)));

    /** The restored "ancient" golden apple. */
    public static final DeferredItem<RegalGoldenAppleItem> REGAL_GOLDEN_APPLE = ITEMS.registerItem(
            "regal_golden_apple",
            properties -> new RegalGoldenAppleItem(
                    appleProperties(properties, Rarity.EPIC)
                            .enchantable(AppleEnchanting.ENCHANTMENT_VALUE)));

    /** Immortal apple inheriting the modern apple's food/effect behaviour. */
    public static final DeferredItem<ImmortalGoldenAppleItem> IMMORTAL_ENCHANTED_GOLDEN_APPLE = ITEMS.registerItem(
            "immortal_enchanted_golden_apple",
            properties -> new ImmortalGoldenAppleItem(
                    appleProperties(properties, Rarity.EPIC)
                            .enchantable(AppleEnchanting.ENCHANTMENT_VALUE), false));

    /** Immortal apple inheriting the old/regal apple's behaviour. */
    public static final DeferredItem<ImmortalGoldenAppleItem> IMMORTAL_REGAL_GOLDEN_APPLE = ITEMS.registerItem(
            "immortal_regal_golden_apple",
            properties -> new ImmortalGoldenAppleItem(
                    appleProperties(properties, Rarity.EPIC)
                            .enchantable(AppleEnchanting.ENCHANTMENT_VALUE), true));

    private ModItems() {
    }

    private static Item.Properties appleProperties(Item.Properties properties, Rarity rarity) {
        FoodProperties food = new FoodProperties.Builder()
                .nutrition(4)
                .saturationModifier(1.2f)
                .alwaysEdible()
                .build();
        Consumable consumable = Consumable.builder()
                .consumeSeconds(1.6f)
                .animation(ItemUseAnimation.EAT)
                .sound(SoundEvents.GENERIC_EAT)
                .hasConsumeParticles(true)
                .build();
        return properties
                .stacksTo(1)
                .rarity(rarity)
                .food(food, consumable)
                .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
    }
}
