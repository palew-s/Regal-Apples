package com.regalapples;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.resources.Identifier;

/**
 * Single source of truth for the adapter table.
 *
 * <p>Implemented vanilla enchantments:
 * <ul>
 *   <li>extra independent hit: Sharpness, Smite, Bane of Arthropods;</li>
 *   <li>virtual-level merge: Looting, Fire Aspect, Sweeping Edge, Knockback,
 *       Power, Punch, Lunge, Wind Burst, Flame, Multishot, Quick Charge,
 *       Impaling, Thorns, Soul Speed, Swift Sneak, Efficiency, Fortune,
 *       Respiration, Frost Walker, Unbreaking and Lure;</li>
 *   <li>outermost multiplier: Protection, Fire Protection, Feather Falling,
 *       Blast Protection, Projectile Protection;</li>
 *   <li>special rules: Mending, the two curses, Channeling, Loyalty, Riptide,
 *       Infinity, Piercing, Density, Breach, Depth Strider, Aqua Affinity,
 *       Silk Touch and Luck of the Sea.</li>
 * </ul>
 * Every vanilla enchantment now has a behavior adapter; unknown or modded
 * enchantment ids still fall back to the reserved no-op entry.</p>
 */
public final class InfusionAdapters {
    public static final InfusionAdapter UNADAPTED = new SimpleAdapter(
            InfusionKind.UNADAPTED, UnadaptedCategory.UNCLASSIFIED);

    private static final Map<Identifier, InfusionAdapter> ADAPTERS = new HashMap<>();

    static {
        extra("sharpness", "smite", "bane_of_arthropods");

        virtualLevel(
                "looting", "fire_aspect", "sweeping_edge", "knockback", "power", "punch",
                "lunge", "wind_burst", "flame", "multishot", "quick_charge", "impaling",
                "thorns", "soul_speed", "swift_sneak", "efficiency", "fortune",
                "respiration", "frost_walker", "unbreaking", "lure");

        outermost("protection", "fire_protection", "feather_falling",
                "blast_protection", "projectile_protection");

        register("mending", InfusionKind.SPECIAL_RULE, UnadaptedCategory.NONE);
        register("binding_curse", InfusionKind.SPECIAL_RULE, UnadaptedCategory.NONE);
        register("vanishing_curse", InfusionKind.SPECIAL_RULE, UnadaptedCategory.NONE);
        special("channeling", "loyalty", "riptide", "infinity", "piercing",
                "density", "breach", "depth_strider", "aqua_affinity", "silk_touch",
                "luck_of_the_sea");
    }

    private InfusionAdapters() {
    }

    private static void extra(String... ids) {
        for (String id : ids) {
            register(id, InfusionKind.EXTRA_INDEPENDENT_HIT, UnadaptedCategory.NONE);
        }
    }

    private static void virtualLevel(String... ids) {
        for (String id : ids) {
            register(id, InfusionKind.VIRTUAL_LEVEL_MERGE, UnadaptedCategory.NONE);
        }
    }

    private static void outermost(String... ids) {
        for (String id : ids) {
            register(id, InfusionKind.OUTERMOST_MULTIPLIER, UnadaptedCategory.NONE);
        }
    }

    private static void special(String... ids) {
        for (String id : ids) {
            register(id, InfusionKind.SPECIAL_RULE, UnadaptedCategory.NONE);
        }
    }

    private static void unadapted(UnadaptedCategory category, String... ids) {
        for (String id : ids) {
            register(id, InfusionKind.UNADAPTED, category);
        }
    }

    private static void register(String id, InfusionKind kind, UnadaptedCategory category) {
        ADAPTERS.put(Identifier.withDefaultNamespace(id), new SimpleAdapter(kind, category));
    }

    public static InfusionAdapter get(Identifier enchantmentId) {
        return ADAPTERS.getOrDefault(enchantmentId, UNADAPTED);
    }

    public static boolean isImplemented(Identifier enchantmentId) {
        return get(enchantmentId).isImplemented();
    }

    public record SimpleAdapter(InfusionKind kind, UnadaptedCategory unadaptedCategory)
            implements InfusionAdapter {
    }
}
