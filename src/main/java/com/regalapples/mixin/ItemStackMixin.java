package com.regalapples.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.regalapples.AppleData;
import com.regalapples.CombatEvents;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    /**
     * Every enchanted golden apple is unstackable, including vanilla ones.
     */
    @Inject(method = "getMaxStackSize", at = @At("HEAD"), cancellable = true)
    private void regalapples$maxStackSize(CallbackInfoReturnable<Integer> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (self.is(Items.ENCHANTED_GOLDEN_APPLE)) {
            cir.setReturnValue(1);
        }
    }

    /**
     * A cursed apple always shows the "cursed golden apple" name, even if it was
     * renamed in an anvil.
     */
    @Inject(method = "getHoverName", at = @At("HEAD"), cancellable = true)
    private void regalapples$hoverName(CallbackInfoReturnable<Component> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (AppleData.isCursedApple(self)) {
            cir.setReturnValue(AppleData.cursedName());
        }
    }

    /**
     * Virtual Unbreaking level merge at the exact point where vanilla rolls its
     * durability formula. The injected method only delegates when the entity is
     * a player with an active Unbreaking infusion.
     */
    @Inject(
            method = "processDurabilityChange(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;)I",
            at = @At("HEAD"),
            cancellable = true
    )
    private void regalapples$virtualUnbreaking(int amount, ServerLevel level, LivingEntity entity,
                                               CallbackInfoReturnable<Integer> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (CombatEvents.shouldUseVirtualUnbreaking(self, amount, level, entity)) {
            cir.setReturnValue(CombatEvents.virtualDurabilityChange(level, self, amount,
                    (net.minecraft.world.entity.player.Player) entity));
        }
    }
}
