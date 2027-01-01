package com.regalapples.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.regalapples.InfusionEffects;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.effects.ApplyExhaustion;
import net.minecraft.world.phys.Vec3;

/**
 * Lunge's other effects use the virtual merged level, but its exhaustion must
 * use only the spear's real Lunge level. The merged post-piercing-attack pass
 * calls ApplyExhaustion with actual + infusion; replace just that call with the
 * actual spear level.
 */
@Mixin(ApplyExhaustion.class)
public abstract class ApplyExhaustionMixin {
    @Inject(method = "apply", at = @At("HEAD"), cancellable = true)
    private void regalapples$lungeUsesSpearLevel(
            ServerLevel serverLevel, int enchantmentLevel, EnchantedItemInUse item, Entity entity,
            Vec3 position, CallbackInfo ci) {
        if (!(entity instanceof Player player)) {
            return;
        }
        int infusion = InfusionEffects.level(player, Enchantments.LUNGE);
        if (infusion <= 0) {
            return;
        }

        Holder<Enchantment> lunge = serverLevel.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LUNGE);
        int actual = EnchantmentHelper.getItemEnchantmentLevel(lunge, item.itemStack());
        if (enchantmentLevel != actual + infusion) {
            return;
        }

        ApplyExhaustion self = (ApplyExhaustion) (Object) this;
        player.causeFoodExhaustion(self.amount().calculate(actual));
        ci.cancel();
    }
}
