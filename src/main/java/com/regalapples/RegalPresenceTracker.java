package com.regalapples;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/**
 * Tracks whether the 2-minute Absorption part of "君临天下" is currently
 * included in an entity's absorption amount.
 *
 * <p>Absorption is not an attribute-only effect, so the extra current absorption
 * has to be added/removed together with the custom buff. A concurrent set keeps
 * this safe for the server thread and makes refreshes idempotent.</p>
 */
public final class RegalPresenceTracker {
    private static final Set<UUID> ABSORPTION_GRANTED = ConcurrentHashMap.newKeySet();

    private RegalPresenceTracker() {
    }

    public static void grant(LivingEntity entity) {
        if (entity.level().isClientSide()) {
            return;
        }
        MobEffectInstance instance = entity.getEffect(InfusionEffects.REGAL_PRESENCE);
        if (instance == null) {
            return;
        }
        if (!instance.isInfiniteDuration() && instance.getDuration() <= RegalPresenceEffect.ABSORPTION_PHASE_END) {
            revoke(entity);
            return;
        }
        if (ABSORPTION_GRANTED.add(entity.getUUID())) {
            entity.setAbsorptionAmount(entity.getAbsorptionAmount() + RegalPresenceEffect.ABSORPTION_BONUS);
        }
    }

    public static void revoke(LivingEntity entity) {
        if (ABSORPTION_GRANTED.remove(entity.getUUID())) {
            entity.setAbsorptionAmount(Math.max(0.0f,
                    entity.getAbsorptionAmount() - RegalPresenceEffect.ABSORPTION_BONUS));
        }
    }

    /**
     * Called when a player joins: their current absorption is already stored in
     * player data, so only the bookkeeping set is synchronized.
     */
    public static void syncOnJoin(ServerPlayer player) {
        MobEffectInstance instance = player.getEffect(InfusionEffects.REGAL_PRESENCE);
        if (instance != null && (instance.isInfiniteDuration()
                || instance.getDuration() > RegalPresenceEffect.ABSORPTION_PHASE_END)) {
            ABSORPTION_GRANTED.add(player.getUUID());
        } else {
            ABSORPTION_GRANTED.remove(player.getUUID());
        }
    }

    public static void onLogout(ServerPlayer player) {
        ABSORPTION_GRANTED.remove(player.getUUID());
    }

    public static void clear() {
        ABSORPTION_GRANTED.clear();
    }
}
