package com.regalapples.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.regalapples.LoyaltyEvents;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;

/**
 * Intercepts the two arrow discard paths in onHitEntity:
 * <ul>
 *   <li>ordinal 0: the entity-pierce quota was reached;</li>
 *   <li>ordinal 1: an ordinary (non-piercing) hit asks to discard the arrow.</li>
 * </ul>
 * Loyalty recalls the arrow instead of destroying it, and Piercing infusion
 * keeps it alive after its target quota.
 */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin {
    @Redirect(
            method = "onHitEntity",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/projectile/arrow/AbstractArrow;discard()V",
                    ordinal = 0))
    private void regalapples$pierceQuotaDiscard(AbstractArrow arrow) {
        LoyaltyEvents.onArrowDiscard(arrow, true);
    }

    @Redirect(
            method = "onHitEntity",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/projectile/arrow/AbstractArrow;discard()V",
                    ordinal = 1))
    private void regalapples$normalDiscard(AbstractArrow arrow) {
        LoyaltyEvents.onArrowDiscard(arrow, false);
    }
}
