package com.regalapples;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

@SuppressWarnings("deprecation")
public class RegalGoldenAppleItem extends Item {
    public RegalGoldenAppleItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        return AppleEating.finish(stack, level, entity, AppleEating.Base.REGAL_GOLDEN_APPLE, false);
    }

    @Override
    public Component getName(ItemStack stack) {
        return AppleData.isCursedApple(stack) ? AppleData.cursedName() : super.getName(stack);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return AppleData.barVisible(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return AppleData.barWidth(stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return AppleData.barColor(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.regalapples.regal_apple")
                .withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, display, tooltip, flag);
    }
}
