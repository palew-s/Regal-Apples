package com.regalapples;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Keeps the location-based attributes of Soul Speed in sync when the merged
 * level changes while its vanilla location effect is already active. Vanilla
 * only writes Soul Speed's attribute modifiers when the location effect first
 * becomes active, so the active tracker must be cleared for the next tick to
 * activate it again at the merged level.
 */
public final class VirtualEnchantmentEvents {
    /**
     * Location effects must be re-evaluated after the effect add/remove that
     * triggered this work has fully completed. {@code server.execute} can run
     * the task immediately when called on the server thread, i.e. still inside
     * the MobEffectEvent before the active effect map is updated. Queue the
     * entity and re-evaluate once at the end of the next server tick instead.
     */
    private static final Set<LivingEntity> PENDING_LOCATION_REFRESH =
            Collections.newSetFromMap(new WeakHashMap<>());

    private VirtualEnchantmentEvents() {
    }

    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (isInfusion(event.getEffectInstance(), Enchantments.SOUL_SPEED)) {
            // MobEffectEvent.Added fires before the effect is inserted into the
            // entity's active map. Queue the re-evaluation for after insertion.
            VirtualEnchantments.clearSoulSpeedLocation(event.getEntity());
            scheduleLocationReevaluation(event.getEntity());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onEffectRemoved(MobEffectEvent.Remove event) {
        handleInfusionRemoval(event.getEntity(), event.getEffect());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING_LOCATION_REFRESH.isEmpty()) {
            return;
        }
        List<LivingEntity> pending = new ArrayList<>(PENDING_LOCATION_REFRESH);
        PENDING_LOCATION_REFRESH.clear();
        for (LivingEntity entity : pending) {
            if (entity.isAlive()) {
                VirtualEnchantments.reapplyLocationEffects(entity);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onEffectExpired(MobEffectEvent.Expired event) {
        MobEffectInstance instance = event.getEffectInstance();
        if (instance != null) {
            handleInfusionRemoval(event.getEntity(), instance.getEffect());
        }
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getSlot() == EquipmentSlot.FEET && event.getEntity() instanceof LivingEntity entity
                && InfusionEffects.level(entity, Enchantments.SOUL_SPEED) > 0) {
            // Vanilla's equipment-change pass calls runLocationChangedEffects
            // immediately afterwards, so clearing here is enough.
            VirtualEnchantments.clearSoulSpeedLocation(entity);
        }
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        if (InfusionEffects.level(player, Enchantments.SOUL_SPEED) > 0) {
            VirtualEnchantments.refreshSoulSpeedLocation(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Player player = event.getEntity();
        if (InfusionEffects.level(player, Enchantments.SOUL_SPEED) > 0) {
            VirtualEnchantments.refreshSoulSpeedLocation(player);
        }
    }

    private static void handleInfusionRemoval(LivingEntity entity, Holder<MobEffect> effect) {
        if (isInfusion(effect, Enchantments.SOUL_SPEED)) {
            // The remove/expire event fires before the effect leaves the active
            // map, so clear now and re-evaluate after the removal completes.
            VirtualEnchantments.clearSoulSpeedLocation(entity);
            scheduleLocationReevaluation(entity);
        } else if (isInfusion(effect, Enchantments.FROST_WALKER)) {
            VirtualEnchantments.clearLocationEffect(entity, Enchantments.FROST_WALKER);
        }
    }

    private static void scheduleLocationReevaluation(LivingEntity entity) {
        if (entity.level() instanceof ServerLevel) {
            PENDING_LOCATION_REFRESH.add(entity);
        }
    }

    private static boolean isInfusion(MobEffectInstance instance, ResourceKey<Enchantment> key) {
        return instance != null && isInfusion(instance.getEffect(), key);
    }

    private static boolean isInfusion(Holder<MobEffect> effect, ResourceKey<Enchantment> key) {
        return effect.value() == InfusionEffects.byKey(key).value();
    }
}
