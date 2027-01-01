package com.regalapples.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.regalapples.VirtualEnchantments;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Attribute read overrides for Respiration (linear oxygen bonus) and Depth
 * Strider (fractional water movement efficiency, capped at 1.0).
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Redirect(
            method = "decreaseAirSupply",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;getValue()D"))
    private double regalapples$mergedRespiration(AttributeInstance instance) {
        LivingEntity self = (LivingEntity) (Object) this;
        return VirtualEnchantments.mergedOxygenBonus(self, instance.getValue());
    }

    @Redirect(
            method = "travelInWater",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double regalapples$mergedWaterMovement(LivingEntity self, Holder<Attribute> attribute) {
        double current = self.getAttributeValue(attribute);
        if (attribute.is(Attributes.WATER_MOVEMENT_EFFICIENCY)) {
            return VirtualEnchantments.mergedWaterMovement(self, current);
        }
        return current;
    }
}
