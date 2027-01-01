package com.regalapples;

import java.util.List;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Depth Strider infusion's deep-sea perception.
 *
 * <p>While in water the player gets Night Vision (refreshed every second, so it
 * lingers for at most a short time after leaving the water) and a periodic
 * sonar pulse applies Glowing to nearby living entities. The level controls the
 * sonar radius and frequency:
 * I = 16 blocks / 4s, II = 24 blocks / 3s, III = 32 blocks / 2s.</p>
 *
 * <p>It intentionally grants no oxygen or mining-speed bonus; those belong to
 * Respiration and Aqua Affinity. The ordinary Depth Strider water-movement
 * bonus is handled by the attribute read override.</p>
 */
public final class DepthStriderInfusion {
    private static final int NIGHT_VISION_DURATION = 100;
    private static final int SONAR_GLOW_DURATION = 100;

    private DepthStriderInfusion() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        // All cadences are multiples of 20 ticks, so one check per second is enough.
        if (player.tickCount % 20 != 0) {
            return;
        }
        int infusion = InfusionEffects.level(player, Enchantments.DEPTH_STRIDER);
        if (infusion <= 0 || !isInWater(player)) {
            return;
        }

        refreshNightVision(player);

        int tier = Math.min(infusion, 3);
        int interval = 80 - (tier - 1) * 20;
        if (player.tickCount % interval != 0) {
            return;
        }
        int radius = 16 + (tier - 1) * 8;
        List<LivingEntity> nearby = level.getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(radius),
                entity -> entity != player && entity.isAlive() && !entity.isSpectator());
        for (LivingEntity target : nearby) {
            MobEffectInstance existing = target.getEffect(MobEffects.GLOWING);
            if (existing == null || existing.getDuration() < SONAR_GLOW_DURATION) {
                target.addEffect(new MobEffectInstance(
                        MobEffects.GLOWING, SONAR_GLOW_DURATION, 0, true, false, true));
            }
        }
    }

    private static boolean isInWater(Player player) {
        return player.isInWater() || player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER);
    }

    private static void refreshNightVision(Player player) {
        MobEffectInstance existing = player.getEffect(MobEffects.NIGHT_VISION);
        if (existing == null || existing.getDuration() < NIGHT_VISION_DURATION) {
            player.addEffect(new MobEffectInstance(
                    MobEffects.NIGHT_VISION, NIGHT_VISION_DURATION, 0, true, false, true));
        }
    }
}
