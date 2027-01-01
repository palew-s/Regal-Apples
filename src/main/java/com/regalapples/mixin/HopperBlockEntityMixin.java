package com.regalapples.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.regalapples.ImmortalGuard;

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/**
 * One hook covers hoppers, droppers/dispensers inserting into containers and
 * hopper minecarts: all of them funnel item movement through
 * HopperBlockEntity#addItem.
 */
@Mixin(HopperBlockEntity.class)
public abstract class HopperBlockEntityMixin {
    @Inject(
            method = "addItem(Lnet/minecraft/world/Container;Lnet/minecraft/world/Container;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/Direction;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("RETURN")
    )
    private static void regalapples$afterAutomationTransfer(Container from, Container container,
                                                             ItemStack itemStack, Direction direction,
                                                             CallbackInfoReturnable<ItemStack> cir) {
        if (from != null && from != container) {
            ImmortalGuard.checkContainer(from, null, "automation_source");
        }
        if (container != null) {
            ImmortalGuard.checkContainer(container, null, "automation_destination");
        }
    }
}
