package com.regalapples;

import org.apache.commons.lang3.mutable.MutableFloat;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public final class CombatEvents {
    private CombatEvents() {
    }

    /**
     * Handles the two old-apple effects that cannot be expressed as a simple
     * attribute (fire immunity and 20% damage resistance) plus the independent
     * Sharpness/Smite/Bane damage judgement.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();

        if (target.hasEffect(InfusionEffects.REGAL_PRESENCE)
                && source.is(DamageTypeTags.IS_FIRE)
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !source.is(DamageTypeTags.BYPASSES_EFFECTS)) {
            event.setCanceled(true);
            return;
        }

        if (!(source.getDirectEntity() instanceof Player attacker)
                || attacker == target
                || !source.is(DamageTypeTags.IS_PLAYER_ATTACK)) {
            return;
        }

        float bonus = 0.0f;

        int sharpness = InfusionEffects.level(attacker, Enchantments.SHARPNESS);
        if (sharpness > 0) {
            // 1.0 at I, +0.5 per level above I (current vanilla formula).
            bonus += 1.0f + 0.5f * (sharpness - 1);
        }

        int smite = InfusionEffects.level(attacker, Enchantments.SMITE);
        if (smite > 0 && hasEntityTag(target, EntityTypeTags.SENSITIVE_TO_SMITE)) {
            bonus += 2.5f * smite;
        }

        int bane = InfusionEffects.level(attacker, Enchantments.BANE_OF_ARTHROPODS);
        if (bane > 0 && hasEntityTag(target, EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS)) {
            bonus += 2.5f * bane;
        }

        if (bonus > 0.0f) {
            // The attack cooldown has already been applied to the base amount.
            // Adding here therefore bypasses cooldown damage swallowing, while
            // still letting armour use its normal reduction.
            event.setAmount(event.getAmount() + bonus);
        }
    }

    private static boolean hasEntityTag(LivingEntity entity,
                                        net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> tag) {
        return entity.getType().getTags().anyMatch(tag::equals);
    }

    /**
     * 君临天下's Resistance I: 20% reduction after armour, like the old apple.
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        if (!event.getEntity().hasEffect(InfusionEffects.REGAL_PRESENCE)) {
            return;
        }
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_RESISTANCE)
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || source.is(DamageTypeTags.BYPASSES_EFFECTS)) {
            return;
        }
        event.setNewDamage(event.getNewDamage() * 0.8f);
    }

    /**
     * Called from the ItemStack mixin before vanilla rolls Unbreaking.
     * Small Bite apples use their own Unbreaking for self-protection instead.
     */
    public static boolean shouldUseVirtualUnbreaking(ItemStack stack, int amount,
                                                     ServerLevel level, LivingEntity entity) {
        if (!(entity instanceof Player player) || amount <= 0) {
            return false;
        }
        if (!stack.isDamageableItem() || player.hasInfiniteMaterials()) {
            return false;
        }
        if (!InfusionEffects.has(player, Enchantments.UNBREAKING)) {
            return false;
        }
        return !AppleData.isDurableApple(stack);
    }

    /**
     * Virtual level merge: actual Unbreaking level + infusion level is passed
     * through the normal enchantment durability formula exactly once. This is
     * not a second consumption roll.
     */
    public static int virtualDurabilityChange(ServerLevel level, ItemStack stack, int amount, Player player) {
        int infusionLevel = InfusionEffects.level(player, Enchantments.UNBREAKING);
        if (infusionLevel <= 0) {
            return EnchantmentHelper.processDurabilityChange(level, stack, amount);
        }

        MutableFloat value = new MutableFloat(amount);
        Holder<Enchantment> unbreaking = level.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.UNBREAKING);

        boolean found = false;
        for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
            Holder<Enchantment> holder = entry.getKey();
            int itemLevel = entry.getIntValue();
            if (holder.is(Enchantments.UNBREAKING)) {
                itemLevel += infusionLevel;
                found = true;
            }
            holder.value().modifyDurabilityChange(level, itemLevel, stack, value);
        }

        if (!found) {
            unbreaking.value().modifyDurabilityChange(level, infusionLevel, stack, value);
        }
        return value.intValue();
    }
}
