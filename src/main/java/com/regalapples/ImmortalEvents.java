package com.regalapples;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Movement events that cannot be observed through the menu click hook.
 * Automation (hoppers, droppers, dispensers and hopper minecarts) is covered by
 * HopperBlockEntityMixin, which runs after HopperBlockEntity#addItem.
 */
public final class ImmortalEvents {
    private ImmortalEvents() {
    }

    @SubscribeEvent
    public static void onPickup(ItemEntityPickupEvent.Post event) {
        Player player = event.getPlayer();
        if (player instanceof ServerPlayer serverPlayer
                && ImmortalGuard.checkPlayerInventory(serverPlayer, "pickup")) {
            notifyMenus(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        Player player = event.getPlayer();
        if (player instanceof ServerPlayer serverPlayer
                && ImmortalGuard.checkPlayerInventory(serverPlayer, "toss")) {
            notifyMenus(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer
                && ImmortalGuard.checkPlayerInventory(serverPlayer, "craft")) {
            notifyMenus(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            ImmortalGuard.checkMenuContainers(event.getContainer(), serverPlayer, "close");
        }
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof ServerPlayer serverPlayer
                && ImmortalGuard.checkPlayerInventory(serverPlayer, "equipment")) {
            notifyMenus(serverPlayer);
        }
    }

    /**
     * Runs before CurseEvents' LOWEST-priority death handler, so death drops are
     * still in the player inventory when this check happens.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            ImmortalGuard.checkPlayerInventory(serverPlayer, "death");
        }
    }

    public static void notifyMenus(ServerPlayer player) {
        player.inventoryMenu.broadcastChanges();
        player.containerMenu.broadcastChanges();
    }
}
