package com.regalapples;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * "君临天下": the old enchanted golden apple in one independent buff.
 *
 * <ul>
 *   <li>Regeneration II for the first 30 seconds (1 HP every 25 ticks).</li>
 *   <li>Absorption IV for the first 2 minutes (+16 absorption).</li>
 *   <li>Resistance I and Fire Resistance I for the full 5 minutes.</li>
 * </ul>
 *
 * <p>The resistance and fire handling are implemented by CombatEvents; this
 * class owns the healing and the absorption phase.</p>
 */
public class RegalPresenceEffect extends MobEffect {
    public static final int FULL_DURATION = 6000;
    public static final int ABSORPTION_PHASE_END = 3600;
    public static final int REGENERATION_PHASE_END = 5400;
    public static final float ABSORPTION_BONUS = 16.0f;

    public static final Identifier ABSORPTION_MODIFIER =
            RegalApples.id("regal_presence_absorption");

    public RegalPresenceEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFFD700);
        addAttributeModifier(Attributes.MAX_ABSORPTION, ABSORPTION_MODIFIER,
                ABSORPTION_BONUS, AttributeModifier.Operation.ADD_VALUE);
    }

    @Override
    public void onEffectStarted(LivingEntity entity, int amplifier) {
        RegalPresenceTracker.grant(entity);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        if (duration == ABSORPTION_PHASE_END) {
            return true;
        }
        return duration > REGENERATION_PHASE_END && duration % 25 == 0;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        MobEffectInstance instance = entity.getEffect(InfusionEffects.REGAL_PRESENCE);
        if (instance == null) {
            return true;
        }
        int duration = instance.getDuration();
        if (duration > REGENERATION_PHASE_END) {
            entity.heal(1.0f);
        }
        if (duration == ABSORPTION_PHASE_END) {
            RegalPresenceTracker.revoke(entity);
        }
        return true;
    }
}
