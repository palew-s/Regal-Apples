package com.regalapples;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;

/**
 * Mending behaviour for infusion buffs and for Small Bite apples.
 *
 * <p>When a Small Bite + Mending apple is held, it takes priority over every
 * piece of equipment. Otherwise an infusion of Mending repairs the player's
 * held items and armour.</p>
 */
public final class MendingEvents {
    private static final EquipmentSlot[] EQUIPMENT = {
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private MendingEvents() {
    }

    @SubscribeEvent
    public static void onPickupXp(PlayerXpEvent.PickupXp event) {
        Player player = event.getEntity();
        ExperienceOrb orb = event.getOrb();
        int value = orb.getValue();
        if (value <= 0 || player.level().isClientSide()) {
            return;
        }

        // 1. A small-bite apple with Mending takes all repair priority.
        if (hasHeldSelfMendingApple(player)) {
            List<ItemStack> apples = heldSmallBiteMendingApples(player);
            int level = 1;
            for (ItemStack apple : apples) {
                level = Math.max(level, AppleData.enchantmentLevel(apple, Enchantments.MENDING));
            }
            takeOrb(event, orb, value);
            repairBalanced(apples, value * 2 * level);
            return;
        }

        // 2. Ordinary infusion Mending repairs held items and armour.
        if (!InfusionEffects.has(player, Enchantments.MENDING)) {
            return;
        }
        List<ItemStack> equipment = damagedEquipment(player);
        if (equipment.isEmpty()) {
            return;
        }

        int level = InfusionEffects.level(player, Enchantments.MENDING);
        takeOrb(event, orb, value);
        repairBalanced(equipment, value * 2 * level);
    }

    private static boolean hasHeldSelfMendingApple(Player player) {
        return !heldSmallBiteMendingApples(player).isEmpty();
    }

    private static List<ItemStack> heldSmallBiteMendingApples(Player player) {
        List<ItemStack> result = new ArrayList<>(2);
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
            ItemStack stack = player.getItemBySlot(slot);
            if (AppleData.isDurableApple(stack)
                    && AppleData.enchantmentLevel(stack, Enchantments.MENDING) > 0) {
                result.add(stack);
            }
        }
        return result;
    }

    private static List<ItemStack> damagedEquipment(Player player) {
        List<ItemStack> result = new ArrayList<>(EQUIPMENT.length);
        for (EquipmentSlot slot : EQUIPMENT) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.isDamageableItem() && stack.getDamageValue() > 0) {
                result.add(stack);
            }
        }
        return result;
    }

    /**
     * Splits a durability budget evenly between all targets. It never repairs
     * more than the item is actually missing, and it never touches equipment
     * that is not in the candidate list.
     */
    private static void repairBalanced(List<ItemStack> targets, int budget) {
        if (targets.isEmpty() || budget <= 0) {
            return;
        }
        boolean progressed = true;
        while (budget > 0 && progressed) {
            progressed = false;
            for (ItemStack stack : targets) {
                if (stack.getDamageValue() <= 0) {
                    continue;
                }
                stack.setDamageValue(stack.getDamageValue() - 1);
                budget--;
                progressed = true;
                if (budget <= 0) {
                    break;
                }
            }
        }
    }

    private static void takeOrb(PlayerXpEvent.PickupXp event, ExperienceOrb orb, int value) {
        Player player = event.getEntity();
        event.setCanceled(true);
        orb.discard();
        player.giveExperiencePoints(value);
        player.takeXpDelay = 2;
        player.level().playSound(
                null,
                orb.getX(), orb.getY(), orb.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS,
                0.1f,
                0.5f * (1.0f + orb.getRandom().nextFloat() + orb.getRandom().nextFloat()));
    }
}
