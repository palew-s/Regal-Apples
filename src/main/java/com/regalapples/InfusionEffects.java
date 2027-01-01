package com.regalapples;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers one normal MobEffect per vanilla enchantment, plus "君临天下" and
 * the generic no-op fallback for modded enchantments.
 */
public final class InfusionEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, RegalApples.MODID);

    private static final List<KnownInfusion> KNOWN = List.of(
            new KnownInfusion("aqua_affinity", 0x20B2AA),
            new KnownInfusion("bane_of_arthropods", 0x7CFC00),
            new KnownInfusion("binding_curse", 0x3B0A57),
            new KnownInfusion("blast_protection", 0xCD853F),
            new KnownInfusion("breach", 0x8B0000),
            new KnownInfusion("channeling", 0xE0FFFF),
            new KnownInfusion("density", 0xA0522D),
            new KnownInfusion("depth_strider", 0x1E90FF),
            new KnownInfusion("efficiency", 0xC0C0C0),
            new KnownInfusion("feather_falling", 0xF0F8FF),
            new KnownInfusion("fire_aspect", 0xFF4500),
            new KnownInfusion("fire_protection", 0xFF8C00),
            new KnownInfusion("flame", 0xFF6347),
            new KnownInfusion("fortune", 0xFFD700),
            new KnownInfusion("frost_walker", 0x87CEFA),
            new KnownInfusion("impaling", 0x1E90FF),
            new KnownInfusion("infinity", 0x9370DB),
            new KnownInfusion("knockback", 0xFFA500),
            new KnownInfusion("looting", 0xFFD700),
            new KnownInfusion("loyalty", 0x4682B4),
            new KnownInfusion("luck_of_the_sea", 0x00FA9A),
            new KnownInfusion("lunge", 0xFF69B4),
            new KnownInfusion("lure", 0x3CB371),
            new KnownInfusion("mending", 0x55FF55),
            new KnownInfusion("multishot", 0xFFE4B5),
            new KnownInfusion("piercing", 0xC0C0C0),
            new KnownInfusion("power", 0xB22222),
            new KnownInfusion("projectile_protection", 0x8FBC8F),
            new KnownInfusion("protection", 0x6CA6CD),
            new KnownInfusion("punch", 0xFFA07A),
            new KnownInfusion("quick_charge", 0xDAA520),
            new KnownInfusion("respiration", 0x00CED1),
            new KnownInfusion("riptide", 0x00BFFF),
            new KnownInfusion("sharpness", 0xFF6B4A),
            new KnownInfusion("silk_touch", 0xF5F5F5),
            new KnownInfusion("smite", 0xFFE066),
            new KnownInfusion("soul_speed", 0x8A2BE2),
            new KnownInfusion("sweeping_edge", 0xDAA520),
            new KnownInfusion("swift_sneak", 0x708090),
            new KnownInfusion("thorns", 0x8B4513),
            new KnownInfusion("unbreaking", 0xA9A9A9),
            new KnownInfusion("vanishing_curse", 0x4B0082),
            new KnownInfusion("wind_burst", 0xE0FFFF)
    );

    private static final Map<ResourceKey<Enchantment>, DeferredHolder<MobEffect, MobEffect>> BY_ENCHANTMENT =
            new LinkedHashMap<>();
    private static final Map<ResourceKey<Enchantment>, Integer> COLORS = new LinkedHashMap<>();

    public static final DeferredHolder<MobEffect, MobEffect> UNADAPTED = EFFECTS.register(
            "infusion_unadapted",
            () -> new InfusionEffect(MobEffectCategory.NEUTRAL, 0x8A8A8A));

    public static final DeferredHolder<MobEffect, RegalPresenceEffect> REGAL_PRESENCE = EFFECTS.register(
            "regal_presence", RegalPresenceEffect::new);

    static {
        for (KnownInfusion infusion : KNOWN) {
            // These are vanilla enchantments: their registry keys must use the
            // "minecraft" namespace. Using the mod namespace here made every
            // vanilla enchantment fall back to infusion_unadapted.
            ResourceKey<Enchantment> key = ResourceKey.create(
                    Registries.ENCHANTMENT, Identifier.withDefaultNamespace(infusion.id()));
            InfusionAdapter adapter = InfusionAdapters.get(key.identifier());
            MobEffectCategory category;
            if (adapter.kind() == InfusionKind.UNADAPTED) {
                category = MobEffectCategory.NEUTRAL;
            } else if (infusion.id().endsWith("_curse")) {
                category = MobEffectCategory.HARMFUL;
            } else {
                category = MobEffectCategory.BENEFICIAL;
            }

            DeferredHolder<MobEffect, MobEffect> holder = EFFECTS.register(
                    "infusion_" + infusion.id(),
                    () -> new InfusionEffect(category, infusion.color()));
            BY_ENCHANTMENT.put(key, holder);
            COLORS.put(key, infusion.color());
        }
    }

    private InfusionEffects() {
    }

    public static List<KnownInfusion> known() {
        return KNOWN;
    }

    public static DeferredHolder<MobEffect, MobEffect> forEnchantment(Holder<Enchantment> enchantment) {
        ResourceKey<Enchantment> key = enchantment.unwrapKey().orElse(null);
        if (key == null) {
            return UNADAPTED;
        }
        return BY_ENCHANTMENT.getOrDefault(key, UNADAPTED);
    }

    public static DeferredHolder<MobEffect, MobEffect> byKey(ResourceKey<Enchantment> key) {
        return BY_ENCHANTMENT.getOrDefault(key, UNADAPTED);
    }

    public static boolean isKnown(ResourceKey<Enchantment> key) {
        return BY_ENCHANTMENT.containsKey(key);
    }

    public static boolean has(LivingEntity entity, ResourceKey<Enchantment> key) {
        DeferredHolder<MobEffect, MobEffect> holder = BY_ENCHANTMENT.get(key);
        return holder != null && entity.hasEffect(holder);
    }

    public static int level(LivingEntity entity, ResourceKey<Enchantment> key) {
        DeferredHolder<MobEffect, MobEffect> holder = BY_ENCHANTMENT.get(key);
        if (holder == null) {
            return 0;
        }
        MobEffectInstance instance = entity.getEffect(holder);
        return instance == null ? 0 : instance.getAmplifier() + 1;
    }

    public static int color(ResourceKey<Enchantment> key) {
        return COLORS.getOrDefault(key, 0x8A8A8A);
    }

    public static List<DeferredHolder<MobEffect, MobEffect>> allEnchantmentEffects() {
        return new ArrayList<>(BY_ENCHANTMENT.values());
    }

    public record KnownInfusion(String id, int color) {
    }
}
