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

/**
 * An Immortal Golden Apple. Two runtime items are used so that the modern and
 * old bases keep their original eating behaviour without hidden NBT flags.
 */
@SuppressWarnings("deprecation")
public class ImmortalGoldenAppleItem extends Item {
    private final boolean regalBase;

    public ImmortalGoldenAppleItem(Properties properties, boolean regalBase) {
        super(properties);
        this.regalBase = regalBase;
    }

    public boolean isRegalBase() {
        return regalBase;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        return AppleEating.finish(stack, level, entity,
                regalBase ? AppleEating.Base.IMMORTAL_REGAL : AppleEating.Base.IMMORTAL_ENCHANTED,
                true);
    }

    @Override
    public Component getName(ItemStack stack) {
        return AppleData.isCursedApple(stack) ? AppleData.cursedName() : super.getName(stack);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable(regalBase
                        ? "tooltip.regalapples.immortal.regal"
                        : "tooltip.regalapples.immortal.enchanted")
                .withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.regalapples.immortal.unique")
                .withStyle(ChatFormatting.DARK_GRAY));
        super.appendHoverText(stack, context, display, tooltip, flag);
    }
}
