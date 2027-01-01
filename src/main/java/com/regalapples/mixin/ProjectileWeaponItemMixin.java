package com.regalapples.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.regalapples.InfusionEffects;

import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Infinity infusion: ammo use is zero for arrows and tipped/potion arrows, just
 * like the vanilla Infinity effect but extended to tipped arrows. Fireworks and
 * other crossbow ammunition are unchanged.
 */
@Mixin(ProjectileWeaponItem.class)
public abstract class ProjectileWeaponItemMixin {
    @Inject(method = "useAmmo", at = @At("HEAD"), cancellable = true)
    private static void regalapples$infinityInfusion(
            ItemStack weapon, ItemStack projectile, LivingEntity holder, boolean forceInfinite,
            CallbackInfoReturnable<ItemStack> cir) {
        if (forceInfinite || !(projectile.getItem() instanceof ArrowItem)) {
            return;
        }
        if (InfusionEffects.level(holder, Enchantments.INFINITY) <= 0) {
            return;
        }

        ItemStack copy = projectile.copyWithCount(1);
        copy.set(DataComponents.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
        cir.setReturnValue(copy);
    }
}
