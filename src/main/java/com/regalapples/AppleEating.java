package com.regalapples;

import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Eating logic shared by vanilla golden/enchanted apples and the mod's own
 * apples.
 *
 * <p>Without Small Bite the apple is consumed once and gives its full food
 * value. With Small Bite every bite gives half the food value and one point of
 * durability damage; the item is consumed when that durability runs out.</p>
 */
public final class AppleEating {
    public enum Base {
        GOLDEN_APPLE,
        ENCHANTED_GOLDEN_APPLE,
        REGAL_GOLDEN_APPLE,
        IMMORTAL_ENCHANTED,
        IMMORTAL_REGAL
    }

    private AppleEating() {
    }

    public static ItemStack finish(ItemStack stack, Level level, LivingEntity entity,
                                   Base base, boolean immortal) {
        if (stack.isEmpty() || !(level instanceof ServerLevel)) {
            return stack;
        }

        if (immortal) {
            // Immortal apples never keep Small Bite, even if one was added by a command.
            AppleData.syncDurability(stack);
        }

        Consumable consumable = stack.get(DataComponents.CONSUMABLE);
        if (consumable != null) {
            consumable.emitParticlesAndSounds(entity.getRandom(), entity, stack, 16);
        }

        boolean smallBite = !immortal && AppleData.hasSmallBite(stack);
        if (smallBite) {
            // Handles apples whose Small Bite level was added by a command or a
            // datapack and therefore did not pass through the anvil normalizer.
            AppleData.syncDurability(stack);
        }
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food != null && entity instanceof Player player) {
            int nutrition = smallBite ? Math.max(1, food.nutrition() / 2) : food.nutrition();
            float saturation = smallBite ? food.saturation() * 0.5f : food.saturation();
            player.getFoodData().eat(nutrition, saturation);
        }

        applyBaseEffects(entity, base);
        InfusionService.applyFromApple(entity, stack, smallBite);

        if (entity instanceof ServerPlayer serverPlayer) {
            serverPlayer.awardStat(Stats.ITEM_USED.get(stack.getItem()));
            CriteriaTriggers.CONSUME_ITEM.trigger(serverPlayer, stack);
        }
        entity.gameEvent(GameEvent.EAT);

        if (immortal) {
            return stack;
        }

        if (smallBite) {
            int unbreaking = AppleData.enchantmentLevel(stack, Enchantments.UNBREAKING);
            boolean prevented = unbreaking > 0
                    && entity.getRandom().nextFloat() < (float) unbreaking / (unbreaking + 1);
            if (!prevented) {
                int max = AppleData.maxDurability(stack);
                int damage = stack.getDamageValue() + 1;
                if (damage >= max) {
                    stack.shrink(1);
                } else {
                    stack.setDamageValue(damage);
                }
            }
        } else {
            stack.shrink(1);
        }
        return stack;
    }

    private static void applyBaseEffects(LivingEntity entity, Base base) {
        switch (base) {
            case GOLDEN_APPLE -> {
                entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
                entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 0));
            }
            case ENCHANTED_GOLDEN_APPLE, IMMORTAL_ENCHANTED -> {
                // Current vanilla enchanted golden apple values (26.4.1).
                entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 1));
                entity.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 6000, 0));
                entity.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 6000, 0));
                entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 3));
            }
            case REGAL_GOLDEN_APPLE, IMMORTAL_REGAL -> InfusionService.applyRegalPresence(entity);
        }
    }
}
