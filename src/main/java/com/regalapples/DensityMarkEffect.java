package com.regalapples;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * "致密标记": applied by a Density-infusion smash attack to its main target.
 *
 * <p>Levels are capped at V. Each level gives +5% generic damage taken, -0.10
 * knockback resistance and -5% movement speed. The mark lasts 2 seconds per
 * level, capped at 10 seconds. The smash hit that creates the mark is never
 * amplified by it.</p>
 */
public class DensityMarkEffect extends MobEffect {
    public static final int MAX_LEVEL = 5;
    public static final int DURATION_PER_LEVEL_TICKS = 40;
    public static final int MAX_DURATION_TICKS = 200;
    public static final float VULNERABILITY_PER_LEVEL = 0.05f;

    public DensityMarkEffect() {
        super(MobEffectCategory.HARMFUL, 0x5A4A38);
        addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE,
                RegalApples.id("density_mark_knockback"), -0.10,
                AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.MOVEMENT_SPEED,
                RegalApples.id("density_mark_speed"), -0.05,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    public static int cappedLevel(int level) {
        return Math.min(Math.max(level, 1), MAX_LEVEL);
    }

    public static int durationForLevel(int level) {
        return Math.min(cappedLevel(level) * DURATION_PER_LEVEL_TICKS, MAX_DURATION_TICKS);
    }

    public static float vulnerabilityForLevel(int level) {
        return VULNERABILITY_PER_LEVEL * cappedLevel(level);
    }
}
