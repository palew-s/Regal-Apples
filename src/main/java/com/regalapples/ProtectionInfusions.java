package com.regalapples;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * The five protection infusions.
 *
 * <p>They form a separate, outermost multiplicative damage layer. By the time
 * {@link LivingDamageEvent.Pre} fires, vanilla armour, resistance, enchantment
 * protection and all other regular reductions have already been applied. The
 * protection infusions multiply the remaining damage once, after those
 * reductions. Nothing is cancelled or clamped, so this layer also applies to
 * fall, magic, sonic, void, hunger and generic_kill damage. Multiple matching
 * protection infusions multiply with each other rather than adding.</p>
 */
public final class ProtectionInfusions {
    /** 0, 10%, 14%, 18%, 25% reduction for levels 0..IV. */
    private static final float[] FACTORS = {
            1.0f, 0.90f, 0.86f, 0.82f, 0.75f
    };

    private ProtectionInfusions() {
    }

    /**
     * Levels above the vanilla maximum IV use the level-IV factor. There is no
     * independent cap on the combined reduction: every matching infusion
     * contributes its own multiplicative factor.
     */
    public static float factorForLevel(int level) {
        if (level <= 0) {
            return 1.0f;
        }
        return FACTORS[Math.min(level, FACTORS.length - 1)];
    }

    /**
     * Combined factor for all protection infusions on the victim that match the
     * damage source. The global Protection infusion always participates; each
     * specialised infusion participates only when its damage-type tag matches.
     */
    public static float damageFactor(LivingEntity target, DamageSource source) {
        float factor = factorForLevel(InfusionEffects.level(target, Enchantments.PROTECTION));

        if (source.is(DamageTypeTags.IS_FIRE)) {
            factor *= factorForLevel(InfusionEffects.level(target, Enchantments.FIRE_PROTECTION));
        }
        if (source.is(DamageTypeTags.IS_FALL)) {
            factor *= factorForLevel(InfusionEffects.level(target, Enchantments.FEATHER_FALLING));
        }
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            factor *= factorForLevel(InfusionEffects.level(target, Enchantments.BLAST_PROTECTION));
        }
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            factor *= factorForLevel(InfusionEffects.level(target, Enchantments.PROJECTILE_PROTECTION));
        }

        return factor;
    }

    /**
     * LOWEST priority makes this the last regular reduction in the damage
     * pipeline. The event is never cancelled and the damage is never rounded,
     * so low-damage sources such as hunger stay fractional.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        float factor = damageFactor(event.getEntity(), event.getSource());
        if (factor != 1.0f) {
            event.setNewDamage(event.getNewDamage() * factor);
        }
    }
}
