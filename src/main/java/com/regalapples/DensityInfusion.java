package com.regalapples;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Density infusion: a falling smash attack marks only its main target. The
 * smash's own damage formula is untouched; the mark amplifies later damage and
 * reduces the target's knockback resistance and movement speed.
 */
public final class DensityInfusion {
    private DensityInfusion() {
    }

    /**
     * Called after a post-attack pass. Only mace-smash damage reaches this path,
     * so the current hit has already been fully calculated without the mark.
     */
    public static void applyMark(ServerLevel level, Entity victim, DamageSource source) {
        if (!source.is(DamageTypeTags.IS_MACE_SMASH)) {
            return;
        }
        if (!(source.getDirectEntity() instanceof LivingEntity attacker)) {
            return;
        }
        int infusion = InfusionEffects.level(attacker, Enchantments.DENSITY);
        if (infusion <= 0) {
            return;
        }
        if (!(victim instanceof LivingEntity target) || !target.isAlive()) {
            return;
        }

        int markLevel = DensityMarkEffect.cappedLevel(infusion);
        int amplifier = markLevel - 1;
        int duration = DensityMarkEffect.durationForLevel(markLevel);

        MobEffectInstance existing = target.getEffect(ModEffects.DENSITY_MARK);
        if (existing != null) {
            if (existing.getAmplifier() > amplifier) {
                return;
            }
            if (existing.getAmplifier() == amplifier) {
                duration = Math.max(duration, existing.getDuration());
            }
        }

        target.addEffect(new MobEffectInstance(
                ModEffects.DENSITY_MARK, duration, amplifier, false, true, true));
    }

    /**
     * The mark's generic vulnerability. Runs at LOWEST, after armor, resistance
     * and vanilla enchantment protection, like the protection infusions. Both
     * are multiplicative so their relative order does not matter.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        MobEffectInstance mark = event.getEntity().getEffect(ModEffects.DENSITY_MARK);
        if (mark == null) {
            return;
        }
        int level = DensityMarkEffect.cappedLevel(mark.getAmplifier() + 1);
        event.setNewDamage(event.getNewDamage() * (1.0f + DensityMarkEffect.vulnerabilityForLevel(level)));
    }
}
