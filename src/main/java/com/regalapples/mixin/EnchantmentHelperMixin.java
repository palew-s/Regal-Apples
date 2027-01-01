package com.regalapples.mixin;

import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.regalapples.BreachInfusion;
import com.regalapples.ChannelingInfusion;
import com.regalapples.DensityInfusion;
import com.regalapples.InfusionEffects;
import com.regalapples.VirtualEnchantments;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Hooks at the central enchantment-helper calls where vanilla reads a device
 * level. Each hook turns the real equipment level + infusion level into one
 * effective level and leaves the vanilla effect calculation untouched.
 */
@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {
    /**
     * Looting loot-table functions read {@code getEnchantmentLevel}. Add the
     * infusion so EnchantedCountIncrease and the loot chance condition see the
     * merged level.
     */
    @Inject(method = "getEnchantmentLevel", at = @At("RETURN"), cancellable = true)
    private static void regalapples$lootingInfusionLevel(
            Holder<Enchantment> enchantment, LivingEntity entity, CallbackInfoReturnable<Integer> cir) {
        int merged = VirtualEnchantments.withLootingInfusion(enchantment, entity, cir.getReturnValueI());
        if (merged != cir.getReturnValueI()) {
            cir.setReturnValue(merged);
        }
    }

    /**
     * Looting's equipment-drop chance is computed through the equipment
     * iteration rather than getEnchantmentLevel. Visit Looting at the infusion
     * level so its linear equipment-drop effect adds the infusion contribution.
     */
    @Inject(method = "runIterationOnEquipment", at = @At("HEAD"))
    private static void regalapples$lootingEquipmentInfusion(
            LivingEntity owner, EnchantmentHelper.EnchantmentInSlotVisitor method, CallbackInfo ci) {
        VirtualEnchantments.addLootingInfusionToEquipmentIteration(owner, method);
    }

    /**
     * Entity-aware iterations feed the vanilla location/post-attack effect
     * systems. Substitute the merged level for Lunge, Wind Burst, Thorns, Soul
     * Speed and Frost Walker, and add infusion-only visits for missing
     * enchantments.
     */
    @Inject(
            method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentInSlotVisitor;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void regalapples$mergeEntityIteration(
            ItemStack piece, EquipmentSlot slot, LivingEntity owner,
            EnchantmentHelper.EnchantmentInSlotVisitor method, CallbackInfo ci) {
        if (VirtualEnchantments.shouldMergeEntityIteration(owner)) {
            VirtualEnchantments.runMergedEntityIteration(piece, slot, owner, method);
            ci.cancel();
        }
    }

    /**
     * Power and Impaling are damage effects. Vanilla has already applied the
     * real item level by the time this runs; add only the difference to the
     * merged level, respecting each enchantment's own requirements.
     */
    @Inject(method = "modifyDamage", at = @At("RETURN"), cancellable = true)
    private static void regalapples$damageInfusions(
            ServerLevel serverLevel, ItemStack itemStack, Entity victim, DamageSource damageSource,
            float damage, CallbackInfoReturnable<Float> cir) {
        if (!(damageSource.getEntity() instanceof LivingEntity attacker)) {
            return;
        }
        float extra = 0.0f;

        int powerInfusion = InfusionEffects.level(attacker, Enchantments.POWER);
        if (powerInfusion > 0) {
            Holder<Enchantment> power = serverLevel.registryAccess()
                    .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.POWER);
            int actual = EnchantmentHelper.getItemEnchantmentLevel(power, itemStack);
            extra += VirtualEnchantments.extraDamage(
                    serverLevel, itemStack, victim, damageSource, power, actual, powerInfusion);
        }

        int impalingInfusion = InfusionEffects.level(attacker, Enchantments.IMPALING);
        if (impalingInfusion > 0) {
            Holder<Enchantment> impaling = serverLevel.registryAccess()
                    .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.IMPALING);
            int actual = EnchantmentHelper.getItemEnchantmentLevel(impaling, itemStack);
            extra += VirtualEnchantments.extraDamage(
                    serverLevel, itemStack, victim, damageSource, impaling, actual, impalingInfusion);
        }

        if (extra != 0.0f) {
            cir.setReturnValue(cir.getReturnValueF() + extra);
        }
    }

    /**
     * Knockback and Punch share {@code modifyKnockback}. Merge each one with its
     * own infusion level; their own requirements keep Punch on arrows.
     */
    @Inject(method = "modifyKnockback", at = @At("RETURN"), cancellable = true)
    private static void regalapples$knockbackAndPunchInfusion(
            ServerLevel serverLevel, ItemStack itemStack, Entity victim, DamageSource damageSource,
            float knockback, CallbackInfoReturnable<Float> cir) {
        if (!(damageSource.getEntity() instanceof LivingEntity attacker)) {
            return;
        }
        // Knockback stays a direct-attack effect. Arrows use Punch; without
        // this guard the shared modifyKnockback hook would also add Knockback
        // infusion to arrow hits.
        int knockbackInfusion = damageSource.isDirect()
                ? InfusionEffects.level(attacker, Enchantments.KNOCKBACK)
                : 0;
        int punchInfusion = InfusionEffects.level(attacker, Enchantments.PUNCH);
        if (knockbackInfusion <= 0 && punchInfusion <= 0) {
            return;
        }

        float extra = 0.0f;
        if (knockbackInfusion > 0) {
            Holder<Enchantment> knockbackHolder = serverLevel.registryAccess()
                    .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.KNOCKBACK);
            int actual = EnchantmentHelper.getItemEnchantmentLevel(knockbackHolder, itemStack);
            extra += VirtualEnchantments.extraKnockback(
                    serverLevel, itemStack, victim, damageSource, knockbackHolder, actual, knockbackInfusion);
        }
        if (punchInfusion > 0) {
            Holder<Enchantment> punchHolder = serverLevel.registryAccess()
                    .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.PUNCH);
            int actual = EnchantmentHelper.getItemEnchantmentLevel(punchHolder, itemStack);
            extra += VirtualEnchantments.extraKnockback(
                    serverLevel, itemStack, victim, damageSource, punchHolder, actual, punchInfusion);
        }

        if (extra != 0.0f) {
            cir.setReturnValue(cir.getReturnValueF() + extra);
        }
    }

    /**
     * Lure is read only when the fishing bobber is cast. Add the difference
     * between the merged and real rod levels to the reduction vanilla computed.
     */
    @Inject(method = "getFishingTimeReduction", at = @At("RETURN"), cancellable = true)
    private static void regalapples$lureInfusion(
            ServerLevel serverLevel, ItemStack rod, Entity fisher,
            CallbackInfoReturnable<Float> cir) {
        if (!(fisher instanceof LivingEntity living)) {
            return;
        }
        int infusion = InfusionEffects.level(living, Enchantments.LURE);
        if (infusion <= 0) {
            return;
        }
        Holder<Enchantment> lure = serverLevel.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LURE);
        int actual = EnchantmentHelper.getItemEnchantmentLevel(lure, rod);
        float extra = VirtualEnchantments.extraFishingTimeReduction(
                serverLevel, rod, fisher, actual, infusion);
        if (extra != 0.0f) {
            cir.setReturnValue(Math.max(0.0f, cir.getReturnValueF() + extra));
        }
    }

    /**
     * Flame applies to arrows spawned from the weapon. Re-apply its own
     * projectile-spawned effect at the merged level after vanilla.
     */
    @Inject(method = "onProjectileSpawned", at = @At("TAIL"))
    private static void regalapples$flameInfusion(
            ServerLevel serverLevel, ItemStack weapon, Projectile projectileEntity,
            Consumer<ItemStack> onBreak, CallbackInfo ci) {
        VirtualEnchantments.applyFlameInfusion(serverLevel, weapon, projectileEntity, onBreak);
    }

    /**
     * Multishot increases both projectile count and spread. Add the difference
     * between the merged and real levels.
     */
    @Inject(method = "processProjectileCount", at = @At("RETURN"), cancellable = true)
    private static void regalapples$multishotCount(
            ServerLevel serverLevel, ItemStack weapon, Entity shooter, int count,
            CallbackInfoReturnable<Integer> cir) {
        if (!(shooter instanceof LivingEntity holder)) {
            return;
        }
        int infusion = InfusionEffects.level(holder, Enchantments.MULTISHOT);
        if (infusion <= 0) {
            return;
        }
        Holder<Enchantment> multishot = serverLevel.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.MULTISHOT);
        int actual = EnchantmentHelper.getItemEnchantmentLevel(multishot, weapon);
        int extra = VirtualEnchantments.extraProjectileCount(
                serverLevel, weapon, shooter, multishot, actual, infusion);
        if (extra != 0) {
            cir.setReturnValue(cir.getReturnValueI() + extra);
        }
    }

    @Inject(method = "processProjectileSpread", at = @At("RETURN"), cancellable = true)
    private static void regalapples$multishotSpread(
            ServerLevel serverLevel, ItemStack weapon, Entity shooter, float angle,
            CallbackInfoReturnable<Float> cir) {
        if (!(shooter instanceof LivingEntity holder)) {
            return;
        }
        int infusion = InfusionEffects.level(holder, Enchantments.MULTISHOT);
        if (infusion <= 0) {
            return;
        }
        Holder<Enchantment> multishot = serverLevel.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.MULTISHOT);
        int actual = EnchantmentHelper.getItemEnchantmentLevel(multishot, weapon);
        float extra = VirtualEnchantments.extraProjectileSpread(
                serverLevel, weapon, shooter, multishot, actual, infusion);
        if (extra != 0.0f) {
            cir.setReturnValue(cir.getReturnValueF() + extra);
        }
    }

    @Inject(method = "modifyCrossbowChargingTime", at = @At("RETURN"), cancellable = true)
    private static void regalapples$quickChargeInfusion(
            ItemStack crossbow, LivingEntity holder, float time,
            CallbackInfoReturnable<Float> cir) {
        int infusion = InfusionEffects.level(holder, Enchantments.QUICK_CHARGE);
        if (infusion <= 0) {
            return;
        }
        Holder<Enchantment> quickCharge = holder.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.QUICK_CHARGE);
        int actual = EnchantmentHelper.getItemEnchantmentLevel(quickCharge, crossbow);
        float extra = VirtualEnchantments.extraCrossbowChargeTime(
                crossbow, holder, quickCharge, actual, infusion);
        if (extra != 0.0f) {
            cir.setReturnValue(Math.max(0.0f, cir.getReturnValueF() + extra));
        }
    }

    /**
     * Fire Aspect is not additive, so apply its own post-attack effect once at
     * the merged level after vanilla's post-attack pass. The other post-hit
     * special rules are applied at the same point.
     */
    @Inject(method = "doPostAttackEffectsWithItemSourceOnBreak", at = @At("TAIL"))
    private static void regalapples$postAttackInfusions(
            ServerLevel serverLevel, Entity victim, DamageSource damageSource,
            @Nullable ItemStack source, @Nullable Consumer<ItemStack> attackerlessOnBreak, CallbackInfo ci) {
        VirtualEnchantments.applyMergedFireAspect(serverLevel, victim, damageSource, source);
        BreachInfusion.applyTetanus(victim, damageSource);
        ChannelingInfusion.trySummon(serverLevel, victim, damageSource);
        DensityInfusion.applyMark(serverLevel, victim, damageSource);
    }
}
