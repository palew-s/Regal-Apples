package com.regalapples;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * "破伤风": a Breach-infusion target debuff that mirrors Fire Aspect's burning
 * damage — 1 fire damage per second — for 4 seconds per Breach level.
 */
public class TetanusEffect extends MobEffect {
    public TetanusEffect() {
        super(MobEffectCategory.HARMFUL, 0x6B2B1F);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        entity.hurtServer(level, level.damageSources().onFire(), 1.0F);
        return true;
    }
}
