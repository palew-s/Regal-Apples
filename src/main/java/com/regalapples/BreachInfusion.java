package com.regalapples;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Breach infusion: on a direct hit, give the victim "破伤风" (Tetanus).
 * The duration is 4 seconds per Breach level (capped at level IV) and the
 * debuff deals 1 fire damage per second, copied from Fire Aspect.
 */
public final class BreachInfusion {
    private static final int DURATION_PER_LEVEL_TICKS = 80;
    private static final int MAX_LEVEL = 4;

    private BreachInfusion() {
    }

    public static void applyTetanus(Entity victim, DamageSource source) {
        if (!(victim instanceof LivingEntity target) || !target.isAlive() || !source.isDirect()) {
            return;
        }
        if (!(source.getEntity() instanceof LivingEntity attacker)) {
            return;
        }
        int infusion = InfusionEffects.level(attacker, Enchantments.BREACH);
        if (infusion <= 0) {
            return;
        }

        int level = Math.min(infusion, MAX_LEVEL);
        target.addEffect(new MobEffectInstance(
                ModEffects.TETANUS, level * DURATION_PER_LEVEL_TICKS, 0, false, true, true));
    }
}
