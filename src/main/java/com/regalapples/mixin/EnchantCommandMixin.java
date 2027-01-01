package com.regalapples.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.regalapples.AppleData;

import net.minecraft.server.commands.EnchantCommand;
import net.minecraft.world.item.ItemStack;

/**
 * Makes the vanilla {@code /enchant} command honor the golden apple rule:
 * every enchantment is supported and no enchantment conflicts block the apply.
 * Non-apple items keep the vanilla checks.
 */
@Mixin(EnchantCommand.class)
public abstract class EnchantCommandMixin {
    @ModifyExpressionValue(
            method = "enchant",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;supportsEnchantment(Lnet/minecraft/core/Holder;)Z"))
    private static boolean regalapples$goldenAppleSupportsEveryEnchantment(
            boolean original, @Local ItemStack item) {
        return original || AppleData.isApple(item);
    }

    @ModifyExpressionValue(
            method = "enchant",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;isEnchantmentCompatible(Ljava/util/Collection;Lnet/minecraft/core/Holder;)Z"))
    private static boolean regalapples$goldenAppleIgnoresConflicts(
            boolean original, @Local ItemStack item) {
        return original || AppleData.isApple(item);
    }
}
