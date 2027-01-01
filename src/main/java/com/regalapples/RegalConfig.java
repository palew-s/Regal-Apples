package com.regalapples;

import java.util.List;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server-local (non-synced) configuration for the Luck of the Sea infusion's
 * extra treasure roll. Kept in config/regalapples-fishing.toml so server
 * owners can change the chance or edit the treasure pool without rebuilding.
 */
public final class RegalConfig {
    public static final List<String> DEFAULT_LUCK_TREASURE_POOL = List.of(
            "minecraft:name_tag|1|1.0",
            "minecraft:saddle|1|1.0",
            "minecraft:bow|2|1.0",
            "minecraft:fishing_rod|2|1.0",
            "minecraft:book|3|1.0",
            "minecraft:nautilus_shell|1|1.0"
    );

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue LUCK_ENABLED;
    public static final ModConfigSpec.DoubleValue LUCK_CHANCE_PER_LEVEL;
    public static final ModConfigSpec.DoubleValue LUCK_MAX_CHANCE;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> LUCK_TREASURE_POOL;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("luck_of_the_sea");
        LUCK_ENABLED = builder
                .comment("Enable the extra independent Sea's Bounty treasure roll for the Luck of the Sea infusion.")
                .define("enabled", true);
        LUCK_CHANCE_PER_LEVEL = builder
                .comment("Extra roll probability added per infusion level. The final probability is",
                        "min(maxChance, chancePerLevel * level).")
                .defineInRange("chancePerLevel", 0.05, 0.0, 1.0);
        LUCK_MAX_CHANCE = builder
                .comment("Upper bound of the extra roll probability (0.25 means at most 25% per reel-in).")
                .defineInRange("maxChance", 0.25, 0.0, 1.0);
        LUCK_TREASURE_POOL = builder
                .comment("Sea's Bounty treasure pool. Each entry is 'item_id|tier|weight'.",
                        "tier is the minimum infusion level required to roll that entry (default tiers 1-3).",
                        "Delete a line to remove it, or add any item id. Weight is the relative chance within the pool.",
                        "minecraft:bow and minecraft:fishing_rod get vanilla-style random damage + level-30 enchantment;",
                        "minecraft:book becomes a level-30 enchanted book, and other items are given plain.")
                .defineListAllowEmpty("treasurePool", DEFAULT_LUCK_TREASURE_POOL,
                        () -> "minecraft:name_tag|1|1.0", value -> value instanceof String);
        builder.pop();
        SPEC = builder.build();
    }

    private RegalConfig() {
    }
}
