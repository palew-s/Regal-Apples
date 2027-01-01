package com.regalapples;

import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.enchanting.EnchantedBlockLootEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/**
 * Block-loot interactions for Fortune and Silk Touch infusions.
 *
 * <p>Fortune uses NeoForge's sanctioned block-loot enchantment-level event.
 * Silk Touch is a tool predicate, not a numeric loot level, so for a player
 * with the infusion but no real Silk Touch on the tool, the drops are
 * re-evaluated with a temporary copy of the tool carrying real Silk Touch.
 * The smash's own tool and durability are never modified.</p>
 */
public final class BlockLootInfusions {
    private BlockLootInfusions() {
    }

    @SubscribeEvent
    public static void onFortuneLevel(EnchantedBlockLootEvent event) {
        if (!event.getEnchantment().is(Enchantments.FORTUNE)) {
            return;
        }
        if (event.getEntity() instanceof LivingEntity living) {
            int infusion = InfusionEffects.level(living, Enchantments.FORTUNE);
            if (infusion > 0) {
                event.setEnchantmentLevel(event.getEnchantmentLevel() + infusion);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onSilkTouchDrops(BlockDropsEvent event) {
        Entity breaker = event.getBreaker();
        if (!(breaker instanceof LivingEntity living)
                || InfusionEffects.level(living, Enchantments.SILK_TOUCH) <= 0) {
            return;
        }
        ItemStack tool = event.getTool();
        if (tool.isEmpty()) {
            return;
        }

        Holder<Enchantment> silkTouch = living.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
        if (EnchantmentHelper.getItemEnchantmentLevel(silkTouch, tool) > 0) {
            // The real tool already behaves as Silk Touch; vanilla handled it.
            return;
        }

        ItemStack silkTool = tool.copy();
        silkTool.enchant(silkTouch, 1);

        ServerLevel level = event.getLevel();
        List<ItemStack> drops = Block.getDrops(
                event.getState(), level, event.getPos(), event.getBlockEntity(), breaker, silkTool);
        int experience = EnchantmentHelper.processBlockExperience(
                level, silkTool,
                event.getState().getExpDrop(
                        level, event.getPos(), event.getBlockEntity(), breaker, silkTool));
        event.setDroppedExperience(experience);

        List<ItemEntity> itemEntities = event.getDrops();
        itemEntities.clear();
        for (ItemStack stack : drops) {
            if (!stack.isEmpty()) {
                itemEntities.add(new ItemEntity(
                        level,
                        event.getPos().getX() + 0.5,
                        event.getPos().getY() + 0.5,
                        event.getPos().getZ() + 0.5,
                        stack));
            }
        }
    }
}
