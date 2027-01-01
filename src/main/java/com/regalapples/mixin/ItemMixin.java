package com.regalapples.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.regalapples.AppleData;
import com.regalapples.AppleEating;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Adds the bite/infusion finish hook, dynamic cursed name and Small Bite bar to
 * the two vanilla apples. The mod's own apple items override the same methods
 * directly.
 */
@Mixin(Item.class)
public abstract class ItemMixin {
    @Inject(method = "finishUsingItem", at = @At("HEAD"), cancellable = true)
    private void regalapples$finishUsingItem(ItemStack stack, Level level, LivingEntity entity,
                                             CallbackInfoReturnable<ItemStack> cir) {
        Item self = (Item) (Object) this;
        if (self == Items.ENCHANTED_GOLDEN_APPLE) {
            cir.setReturnValue(AppleEating.finish(stack, level, entity,
                    AppleEating.Base.ENCHANTED_GOLDEN_APPLE, false));
        } else if (self == Items.GOLDEN_APPLE && AppleData.isEnchantedApple(stack)) {
            // Includes ordinary golden apples enchanted at an enchanting table
            // (or by a command): their enchantments become infusion buffs on
            // the first bite just like a modern enchanted golden apple.
            cir.setReturnValue(AppleEating.finish(stack, level, entity,
                    AppleEating.Base.GOLDEN_APPLE, false));
        }
    }

    @Inject(method = "getName", at = @At("HEAD"), cancellable = true)
    private void regalapples$getName(ItemStack stack, CallbackInfoReturnable<Component> cir) {
        Item self = (Item) (Object) this;
        if ((self == Items.ENCHANTED_GOLDEN_APPLE && AppleData.isCursedApple(stack))
                || (self == Items.GOLDEN_APPLE && AppleData.hasCurse(stack))) {
            cir.setReturnValue(AppleData.cursedName());
        }
    }

    @Inject(method = "isBarVisible", at = @At("HEAD"), cancellable = true)
    private void regalapples$isBarVisible(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        Item self = (Item) (Object) this;
        if ((self == Items.ENCHANTED_GOLDEN_APPLE || self == Items.GOLDEN_APPLE)
                && AppleData.isDurableApple(stack)) {
            cir.setReturnValue(AppleData.barVisible(stack));
        }
    }

    @Inject(method = "getBarWidth", at = @At("HEAD"), cancellable = true)
    private void regalapples$getBarWidth(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        Item self = (Item) (Object) this;
        if ((self == Items.ENCHANTED_GOLDEN_APPLE || self == Items.GOLDEN_APPLE)
                && AppleData.isDurableApple(stack)) {
            cir.setReturnValue(AppleData.barWidth(stack));
        }
    }

    @Inject(method = "getBarColor", at = @At("HEAD"), cancellable = true)
    private void regalapples$getBarColor(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        Item self = (Item) (Object) this;
        if ((self == Items.ENCHANTED_GOLDEN_APPLE || self == Items.GOLDEN_APPLE)
                && AppleData.isDurableApple(stack)) {
            cir.setReturnValue(AppleData.barColor(stack));
        }
    }
}
