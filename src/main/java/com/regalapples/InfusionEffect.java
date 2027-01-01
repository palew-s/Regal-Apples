package com.regalapples;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * A display-only infusion buff. Adapted effects are consumed by the event
 * handlers; unadapted effects remain visible and harmless.
 */
public class InfusionEffect extends MobEffect {
    public InfusionEffect(MobEffectCategory category, int color) {
        super(category, color);
    }
}
