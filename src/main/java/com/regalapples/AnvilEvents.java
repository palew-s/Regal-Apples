package com.regalapples;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.inventory.AnvilMenu;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.player.AnvilCraftEvent;

public final class AnvilEvents {
    private AnvilEvents() {
    }

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (left.isEmpty() || right.isEmpty() || !AppleData.isApple(left)) {
            return;
        }

        // 1. Enchanted book -> normal golden apple becomes the modern enchanted
        //    apple. Books also add/merge enchantments on already enchanted apples.
        if (right.is(Items.ENCHANTED_BOOK) || right.has(DataComponents.STORED_ENCHANTMENTS)) {
            Outcome outcome = applyBook(left, right, event.getName(), event.getPlayer());
            if (outcome == null) {
                clear(event);
            } else {
                apply(event, outcome);
            }
            return;
        }

        // 2. Left slot  = the durable enchanted golden apple being repaired.
        //    Right slot = ordinary golden apples, the repair material.
        //    Each consumed ordinary golden apple restores 1 durability to the
        //    LEFT-hand apple. The reverse slot order is intentionally rejected.
        if (AppleData.isDurableApple(left) && right.is(Items.GOLDEN_APPLE)
                && left.getDamageValue() > 0) {
            int repair = Math.min(right.getCount(), left.getDamageValue());
            if (repair > 0) {
                ItemStack result = left.copy();
                result.setDamageValue(result.getDamageValue() - repair);
                AppleData.syncDurability(result);
                event.setOutput(result);
                event.setXpCost(repair);
                event.setMaterialCost(repair);
            }
            return;
        }

        // 3. Durable apple + the same apple type: vanilla-style anvil merge.
        if (AppleData.isDurableApple(left) && right.is(left.getItem())) {
            Outcome outcome = mergeApples(left, right, event.getName(), event.getPlayer());
            if (outcome == null) {
                clear(event);
            } else {
                apply(event, outcome);
            }
        }
        // Everything else (including the forbidden normal apple + damaged apple
        // direction) is left untouched/empty.
    }

    private static Outcome applyBook(ItemStack left, ItemStack right, String name, Player player) {
        ItemEnchantments bookEnchantments = EnchantmentHelper.getEnchantmentsForCrafting(right);
        if (bookEnchantments.isEmpty()) {
            return null;
        }

        ItemStack result;
        if (AppleData.isVanillaGoldenApple(left)) {
            result = new ItemStack(Items.ENCHANTED_GOLDEN_APPLE);
            if (left.has(DataComponents.CUSTOM_NAME)) {
                result.set(DataComponents.CUSTOM_NAME, left.get(DataComponents.CUSTOM_NAME));
            }
        } else {
            result = left.copy();
        }

        ItemEnchantments.Mutable current = new ItemEnchantments.Mutable(
                EnchantmentHelper.getEnchantmentsForCrafting(left));
        int price = 0;
        boolean anyApplied = false;

        for (var entry : bookEnchantments.entrySet()) {
            Holder<Enchantment> holder = entry.getKey();
            int incoming = entry.getIntValue();
            if (incoming <= 0) {
                continue;
            }
            if (AppleData.isImmortal(result) && holder.is(AppleData.SMALL_BITE)) {
                continue;
            }

            // Golden apples have no enchantment conflicts, so every book entry
            // is applied (including Sharpness + Smite + Bane together).
            int merged = AppleEnchantments.mergeForAnvil(current, holder, incoming);
            anyApplied = true;
            int fee = Math.max(1, holder.value().getAnvilCost() / 2);
            price += fee * merged;
        }

        if (!anyApplied) {
            return null;
        }

        EnchantmentHelper.setEnchantments(result, current.toImmutable());
        AppleData.syncDurability(result);

        Naming naming = applyName(result, left, name);
        price += naming.cost;

        if (price >= 40 && (player == null || !player.hasInfiniteMaterials())) {
            return null;
        }

        int baseCost = Math.max(left.getOrDefault(DataComponents.REPAIR_COST, 0),
                right.getOrDefault(DataComponents.REPAIR_COST, 0));
        if (!(naming.cost == price && naming.cost > 0)) {
            baseCost = AnvilMenu.calculateIncreasedRepairCost(baseCost);
        }
        result.set(DataComponents.REPAIR_COST, baseCost);

        // Exactly one enchanted book is consumed, even if a command-created
        // stack contains several books.
        return new Outcome(result, price, 1);
    }

    private static Outcome mergeApples(ItemStack left, ItemStack right, String name, Player player) {
        ItemEnchantments rightEnchantments = EnchantmentHelper.getEnchantmentsForCrafting(right);
        ItemEnchantments.Mutable current = new ItemEnchantments.Mutable(
                EnchantmentHelper.getEnchantmentsForCrafting(left));

        int price = 0;
        boolean anyApplied = false;

        for (var entry : rightEnchantments.entrySet()) {
            if (entry.getIntValue() <= 0) {
                continue;
            }
            // No compatibility gate: conflicting enchantments coexist on a
            // golden apple.
            int merged = AppleEnchantments.mergeForAnvil(current, entry.getKey(), entry.getIntValue());
            anyApplied = true;
            price += entry.getKey().value().getAnvilCost() * merged;
        }

        if (!rightEnchantments.isEmpty() && !anyApplied) {
            return null;
        }

        ItemStack result = left.copy();
        EnchantmentHelper.setEnchantments(result, current.toImmutable());

        int leftMax = AppleData.maxDurability(left);
        int leftDamage = left.getDamageValue();
        int rightMax = AppleData.maxDurability(right);
        int rightDamage = right.getDamageValue();
        int newMax = AppleData.smallBiteLevel(result) + 1;
        int remaining = (leftMax - leftDamage)
                + (rightMax > 0 ? rightMax - rightDamage : 0)
                + newMax * 12 / 100;
        int newDamage = AppleData.clamp(newMax - remaining, 0, Math.max(0, newMax - 1));
        result.set(DataComponents.MAX_DAMAGE, newMax);
        result.set(DataComponents.MAX_STACK_SIZE, 1);
        result.set(DataComponents.DAMAGE, newDamage);
        if (newDamage < leftDamage) {
            // Vanilla charges +2 when the right-hand item contributes durability.
            price += 2;
        }

        Naming naming = applyName(result, left, name);
        price += naming.cost;

        if (price <= 0) {
            return null;
        }
        if (price >= 40 && (player == null || !player.hasInfiniteMaterials())) {
            return null;
        }

        int baseCost = Math.max(left.getOrDefault(DataComponents.REPAIR_COST, 0),
                right.getOrDefault(DataComponents.REPAIR_COST, 0));
        if (!(naming.cost == price && naming.cost > 0)) {
            baseCost = AnvilMenu.calculateIncreasedRepairCost(baseCost);
        }
        result.set(DataComponents.REPAIR_COST, baseCost);

        return new Outcome(result, price, 1);
    }

    private static Naming applyName(ItemStack result, ItemStack left, String name) {
        if (name != null && !name.isBlank() && !name.equals(left.getHoverName().getString())) {
            result.set(DataComponents.CUSTOM_NAME, Component.literal(name));
            return new Naming(1);
        }
        if ((name == null || name.isBlank()) && result.has(DataComponents.CUSTOM_NAME)) {
            result.remove(DataComponents.CUSTOM_NAME);
            return new Naming(1);
        }
        return new Naming(0);
    }

    private static void apply(AnvilUpdateEvent event, Outcome outcome) {
        event.setOutput(outcome.output);
        event.setXpCost(outcome.xpCost);
        event.setMaterialCost(outcome.materialCost);
    }

    private static void clear(AnvilUpdateEvent event) {
        event.setOutput(ItemStack.EMPTY);
        event.setXpCost(0);
        event.setMaterialCost(0);
    }

    /**
     * Vanilla clears the whole left anvil slot on take. Every apple operation
     * handled here consumes exactly one left-hand apple, so if the left slot was
     * a command-created stack, put the remaining apples back after the take.
     *
     * <p>The right-hand material is limited to one consumed item through
     * Outcome.materialCost; this hook only deals with the left stack.</p>
     */
    @SubscribeEvent
    public static void onAnvilCraftPost(AnvilCraftEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer)) {
            return;
        }
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        ItemStack output = event.getOutput();
        if (left.getCount() <= 1 || !AppleData.isApple(left) || right.isEmpty()) {
            return;
        }
        // Our apple results are single items. If the carried output is a stack,
        // this was a pure rename and must not be touched.
        if (output.isEmpty() || output.getCount() != 1) {
            return;
        }
        if (!event.getMenu().getSlot(0).getItem().isEmpty()) {
            return;
        }

        event.getMenu().getSlot(0).set(left.copyWithCount(left.getCount() - 1));
    }

    private record Outcome(ItemStack output, int xpCost, int materialCost) {
    }

    private record Naming(int cost) {
    }
}
