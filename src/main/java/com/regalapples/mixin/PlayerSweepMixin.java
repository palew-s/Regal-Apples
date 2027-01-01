package com.regalapples.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.regalapples.VirtualEnchantments;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Player-side virtual merge read overrides for Sweeping Edge (fractional
 * attribute), Efficiency (quadratic attribute) and Aqua Affinity (direct
 * vanilla overlap for the submerged mining speed multiplier).
 */
@Mixin(Player.class)
public abstract class PlayerSweepMixin {
    @Redirect(
            method = "doSweepAttack(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/damagesource/DamageSource;FLnet/minecraft/world/phys/AABB;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double regalapples$mergedSweepingEdgeRatio(Player player, Holder<Attribute> attribute) {
        return VirtualEnchantments.mergedSweepingRatio(player, player.getAttributeValue(attribute));
    }

    /**
     * Efficiency is part of the same getDestroySpeed attribute reads. Only the
     * mining_efficiency read is adjusted; block_break_speed is returned unchanged.
     */
    @Redirect(
            method = "getDestroySpeed(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)F",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double regalapples$mergedMiningAttribute(Player player, Holder<Attribute> attribute) {
        double current = player.getAttributeValue(attribute);
        if (attribute.is(Attributes.MINING_EFFICIENCY)) {
            return VirtualEnchantments.mergedEfficiency(player, current);
        }
        return current;
    }

    @Redirect(
            method = "getDestroySpeed(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)F",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;getValue()D"))
    private double regalapples$aquaAffinityInfusion(AttributeInstance instance) {
        return VirtualEnchantments.mergedAquaSubmergedMining((Player) (Object) this, instance.getValue());
    }
}
