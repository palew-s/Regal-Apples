package com.regalapples;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Luck of the Sea infusion: on every successful fish catch, perform one extra,
 * independent roll (separate from vanilla's treasure probability) for the
 * configurable "Sea's Bounty" pool. The infusion level drives both the extra
 * roll chance and the highest eligible pool tier; one check is made per catch.
 */
public final class LuckOfTheSeaInfusion {
    /** Enchantment level used by vanilla's fishing treasure bow/rod/book rolls. */
    public static final int VANILLA_TREASURE_ENCHANT_LEVEL = 30;
    /** Vanilla fishing treasure applies uniform(0, 0.25) damage fraction to gear. */
    public static final float VANILLA_TREASURE_MAX_DAMAGE_FRACTION = 0.25F;

    /** One extra check per reel-in, even if an event is somehow posted twice for one hook. */
    private static final Set<FishingHook> ROLLED_THIS_CATCH =
            Collections.newSetFromMap(new WeakHashMap<>());

    private LuckOfTheSeaInfusion() {
    }

    /**
     * Called from the FishingHook#retrieve redirect for each successful catch.
     * The returned item is added to the loot list before ItemFishedEvent is
     * constructed, so it is both visible to listeners and actually spawned.
     */
    public static ItemStack rollForCatch(Player player, FishingHook hook) {
        if (!RegalConfig.LUCK_ENABLED.get()) {
            return ItemStack.EMPTY;
        }
        int level = InfusionEffects.level(player, Enchantments.LUCK_OF_THE_SEA);
        if (level <= 0) {
            return ItemStack.EMPTY;
        }
        if (!ROLLED_THIS_CATCH.add(hook)) {
            return ItemStack.EMPTY;
        }
        return rollExtraTreasure(player, level, player.getRandom());
    }

    public static double chanceForLevel(int level) {
        if (level <= 0) {
            return 0.0;
        }
        return Math.min(RegalConfig.LUCK_MAX_CHANCE.get(),
                RegalConfig.LUCK_CHANCE_PER_LEVEL.get() * (double) level);
    }

    /**
     * Performs the independent chance roll and, on success, rolls one item from
     * the configured pool restricted to entries whose tier is at most the
     * infusion level. Returns an empty stack when the check fails or the pool
     * has no eligible entry.
     */
    public static ItemStack rollExtraTreasure(Player player, int level, RandomSource random) {
        if (level <= 0 || !RegalConfig.LUCK_ENABLED.get()) {
            return ItemStack.EMPTY;
        }
        double chance = chanceForLevel(level);
        if (chance <= 0.0 || random.nextFloat() >= chance) {
            return ItemStack.EMPTY;
        }

        List<PoolEntry> eligible = new ArrayList<>();
        double totalWeight = 0.0;
        for (PoolEntry entry : configuredPool()) {
            if (entry.tier() <= level && entry.weight() > 0.0) {
                eligible.add(entry);
                totalWeight += entry.weight();
            }
        }
        if (eligible.isEmpty() || totalWeight <= 0.0) {
            return ItemStack.EMPTY;
        }

        double roll = random.nextDouble() * totalWeight;
        PoolEntry selected = eligible.get(eligible.size() - 1);
        for (PoolEntry entry : eligible) {
            roll -= entry.weight();
            if (roll < 0.0) {
                selected = entry;
                break;
            }
        }
        return createTreasure(player, selected.item(), random);
    }

    /** Parses the configured list, skipping malformed or unknown entries. */
    public static List<PoolEntry> configuredPool() {
        List<PoolEntry> result = new ArrayList<>();
        for (String raw : RegalConfig.LUCK_TREASURE_POOL.get()) {
            if (raw == null) {
                continue;
            }
            String[] parts = raw.split("\\|", -1);
            if (parts.length != 3) {
                warnIgnored(raw, "expected item_id|tier|weight");
                continue;
            }
            Identifier id = Identifier.tryParse(parts[0].trim());
            if (id == null) {
                warnIgnored(raw, "invalid item id");
                continue;
            }
            Optional<Item> item = BuiltInRegistries.ITEM.getOptional(id);
            if (item.isEmpty() || item.get() == Items.AIR) {
                warnIgnored(raw, "unknown or empty item");
                continue;
            }
            int tier;
            double weight;
            try {
                tier = Integer.parseInt(parts[1].trim());
                weight = Double.parseDouble(parts[2].trim());
            } catch (NumberFormatException e) {
                warnIgnored(raw, "tier/weight is not a number");
                continue;
            }
            if (tier < 1 || !(weight > 0.0) || !Double.isFinite(weight)) {
                warnIgnored(raw, "tier must be >= 1 and weight must be a finite positive number");
                continue;
            }
            result.add(new PoolEntry(item.get(), tier, weight));
        }
        return result;
    }

    private static void warnIgnored(String raw, String reason) {
        RegalApples.LOGGER.warn("[regalapples] Ignoring luck_of_the_sea treasurePool entry '{}': {}",
                raw, reason);
    }

    /**
     * Mirrors the vanilla fishing treasure loot functions for the vanilla
     * pool items (bow, fishing_rod, book) and gives any other configured item
     * as a plain stack.
     */
    private static ItemStack createTreasure(Player player, Item item, RandomSource random) {
        ItemStack stack = new ItemStack(item);
        if (item == Items.BOW || item == Items.FISHING_ROD) {
            if (stack.isDamageableItem()) {
                float durabilityFraction = 1.0F
                        - random.nextFloat() * VANILLA_TREASURE_MAX_DAMAGE_FRACTION;
                stack.setDamageValue(Mth.floor(durabilityFraction * stack.getMaxDamage()));
            }
            stack = enchantLikeVanillaTreasure(player, stack, random);
        } else if (item == Items.BOOK) {
            stack = enchantLikeVanillaTreasure(player, stack, random);
        }
        return stack;
    }

    private static ItemStack enchantLikeVanillaTreasure(Player player, ItemStack stack, RandomSource random) {
        HolderLookup.Provider registryAccess = player.registryAccess();
        HolderSet<Enchantment> options = registryAccess
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(EnchantmentTags.ON_RANDOM_LOOT);
        return EnchantmentHelper.enchantItem(random, stack,
                VANILLA_TREASURE_ENCHANT_LEVEL, registryAccess, Optional.of(options));
    }

    public record PoolEntry(Item item, int tier, double weight) {
    }
}
