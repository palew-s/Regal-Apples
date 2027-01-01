package com.regalapples.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.regalapples.InfusionEffects;
import com.regalapples.VirtualEnchantments;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

/**
 * Client-side movement rules: Riptide infusion grants one extra mid-air jump
 * while exposed to rain, and Swift Sneak's client-side sneaking speed read
 * uses the virtual merged level.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerRiptideMixin {
    @Unique
    private boolean regalapples$jumpHeld;

    @Unique
    private boolean regalapples$doubleJumpUsed;

    /**
     * Runs immediately before Player.aiStep would process the normal ground
     * jump, so the extra jump velocity is consumed by this tick's movement.
     */
    @Inject(
            method = "aiStep",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/player/AbstractClientPlayer;aiStep()V",
                    shift = At.Shift.BEFORE
            )
    )
    private void regalapples$riptideDoubleJump(CallbackInfo ci) {
        LocalPlayer self = (LocalPlayer) (Object) this;
        boolean jumpPressed = self.input.keyPresses.jump();
        boolean justPressed = jumpPressed && !this.regalapples$jumpHeld;
        this.regalapples$jumpHeld = jumpPressed;

        if (self.onGround()) {
            this.regalapples$doubleJumpUsed = false;
            return;
        }
        if (!justPressed || this.regalapples$doubleJumpUsed) {
            return;
        }
        if (!self.hasEffect(InfusionEffects.byKey(Enchantments.RIPTIDE))) {
            return;
        }
        if (!self.level().isRainingAt(self.blockPosition())) {
            return;
        }
        if (self.isInWater() || self.isFallFlying() || self.isPassenger()
                || self.isSpectator() || self.onClimbable() || self.getAbilities().flying) {
            return;
        }

        this.regalapples$doubleJumpUsed = true;
        Vec3 movement = self.getDeltaMovement();
        self.setDeltaMovement(movement.x, 0.42, movement.z);
        self.playSound(SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.6F, 1.0F);
    }

    @Redirect(
            method = "modifyInput(Lnet/minecraft/world/phys/Vec2;)Lnet/minecraft/world/phys/Vec2;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double regalapples$mergedSneakingSpeed(LocalPlayer player, Holder<Attribute> attribute) {
        double current = player.getAttributeValue(attribute);
        if (attribute.is(Attributes.SNEAKING_SPEED)) {
            return VirtualEnchantments.mergedSneakingSpeed(player, current);
        }
        return current;
    }
}
