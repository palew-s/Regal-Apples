package com.regalapples;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Channeling infusion: an additional lightning strike on entity hits during a
 * thunderstorm when the victim can see the sky. Built-in cooldowns prevent the
 * same target being struck repeatedly and prevent one projectile from
 * triggering multiple extra bolts.
 */
public final class ChannelingInfusion {
    /** Per-target cooldown: 2 seconds. */
    private static final int TARGET_COOLDOWN_TICKS = 40;
    /** Per-projectile cooldown: 5 seconds, longer than a normal arrow flight. */
    private static final int PROJECTILE_COOLDOWN_TICKS = 100;

    private static final Map<UUID, Long> TARGET_COOLDOWNS = new HashMap<>();
    private static final Map<UUID, Long> PROJECTILE_COOLDOWNS = new HashMap<>();

    private ChannelingInfusion() {
    }

    public static void trySummon(ServerLevel level, Entity victim, DamageSource source) {
        if (!level.isThundering() || victim.isSpectator()) {
            return;
        }
        if (!(source.getEntity() instanceof LivingEntity attacker)
                || !(victim instanceof LivingEntity)
                || attacker == victim) {
            return;
        }
        if (InfusionEffects.level(attacker, Enchantments.CHANNELING) <= 0) {
            return;
        }
        if (!level.canSeeSky(victim.blockPosition())) {
            return;
        }

        long now = level.getGameTime();
        prune(now);

        UUID targetId = victim.getUUID();
        if (isCoolingDown(TARGET_COOLDOWNS, targetId, now)) {
            return;
        }
        Entity directEntity = source.getDirectEntity();
        UUID projectileId = directEntity instanceof Projectile ? directEntity.getUUID() : null;
        if (projectileId != null && isCoolingDown(PROJECTILE_COOLDOWNS, projectileId, now)) {
            return;
        }

        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.setPos(victim.getX(), victim.getY(), victim.getZ());
            level.addFreshEntity(bolt);
        }

        TARGET_COOLDOWNS.put(targetId, now + TARGET_COOLDOWN_TICKS);
        if (projectileId != null) {
            PROJECTILE_COOLDOWNS.put(projectileId, now + PROJECTILE_COOLDOWN_TICKS);
        }
    }

    private static boolean isCoolingDown(Map<UUID, Long> cooldowns, UUID id, long now) {
        Long until = cooldowns.get(id);
        return until != null && now < until;
    }

    private static void prune(long now) {
        if (TARGET_COOLDOWNS.size() > 512) {
            TARGET_COOLDOWNS.entrySet().removeIf(entry -> entry.getValue() <= now);
        }
        if (PROJECTILE_COOLDOWNS.size() > 512) {
            PROJECTILE_COOLDOWNS.entrySet().removeIf(entry -> entry.getValue() <= now);
        }
    }
}
