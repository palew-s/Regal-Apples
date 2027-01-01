package com.regalapples;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.util.Prediction;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Curse infusion rules.
 *
 * <p>Curse effects are permanent until milk or death. When both curses are
 * active milk is rejected and only death removes them.</p>
 */
public final class CurseEvents {
    private CurseEvents() {
    }

    /**
     * Binding curse: items may not be dropped. The item entity was created
     * before the event, so a canceled toss must put the stack back; otherwise
     * the item would simply be deleted.
     */
    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        Player player = event.getPlayer();
        if (!InfusionService.hasBindingCurse(player)) {
            return;
        }

        event.setCanceled(true);
        ItemEntity itemEntity = event.getEntity();
        ItemStack stack = itemEntity.getItem().copy();
        itemEntity.discard();

        if (!stack.isEmpty() && !player.getInventory().add(stack)) {
            // Extremely defensive fallback: never delete the item even if the
            // inventory somehow cannot accept it.
            if (!stack.isEmpty()) {
                player.dropWithoutEvent(stack, true, Prediction.SERVER_ONLY);
            }
        }

        if (player instanceof ServerPlayer serverPlayer) {
            ImmortalEvents.notifyMenus(serverPlayer);
        }
    }

    /**
     * Milk cannot remove the curse pair. Single curses are left entirely to
     * vanilla milk handling.
     */
    @SubscribeEvent
    public static void onUseMilk(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (!event.getItemStack().is(Items.MILK_BUCKET)) {
            return;
        }
        if (!InfusionService.hasBothCurses(player)) {
            return;
        }

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendOverlayMessage(Component.translatable("message.regalapples.milk_blocked"));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        boolean binding = InfusionService.hasBindingCurse(player);
        boolean vanishing = InfusionService.hasVanishingCurse(player);

        if (binding && vanishing) {
            ModAdvancements.award(player, ModAdvancements.ONLY_YOUR_THIS_LIFE_SOUL);
        }

        // Vanishing curse destroys every carried and equipped item. Respect the
        // keepInventory game rule, exactly as vanilla's vanishing curse does.
        if (vanishing && !player.level().getGameRules().get(GameRules.KEEP_INVENTORY)) {
            player.getInventory().clearContent();
        }

        RegalPresenceTracker.revoke(player);
        InfusionService.removeCurseEffects(player);
    }

    /**
     * Binding curse on menu clicks: no item may be thrown, no carried item may
     * be dropped outside the window, and equipment slots (armour + offhand, the
     * last five player-inventory slots) cannot be emptied.
     */
    public static boolean shouldBlockMenuClick(AbstractContainerMenu menu, Player player,
                                               int slotId, int button, ContainerInput input) {
        if (!InfusionService.hasBindingCurse(player)) {
            return false;
        }
        if (input == ContainerInput.THROW) {
            return true;
        }
        if (slotId == AbstractContainerMenu.SLOT_CLICKED_OUTSIDE && input == ContainerInput.PICKUP) {
            return true;
        }
        if (slotId >= 0 && slotId < menu.slots.size()) {
            Slot slot = menu.getSlot(slotId);
            if (slot.container == player.getInventory() && slot.index >= 36 && slot.index <= 40) {
                return true;
            }
        }
        return false;
    }

    /**
     * Low frequency (once per second) state check, staggered by tickCount. It
     * does not scan every inventory slot; inventory effects are event-driven,
     * while this only keeps the permanent curse timers actually permanent.
     */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
            return;
        }

        if (InfusionService.hasBindingCurse(player)) {
            ensurePermanent(player, Enchantments.BINDING_CURSE);
        }
        if (InfusionService.hasVanishingCurse(player)) {
            ensurePermanent(player, Enchantments.VANISHING_CURSE);
        }
    }

    private static void ensurePermanent(ServerPlayer player, net.minecraft.resources.ResourceKey<Enchantment> key) {
        Holder<MobEffect> effect = InfusionEffects.byKey(key);
        MobEffectInstance instance = player.getEffect(effect);
        if (instance != null && instance.getDuration() != MobEffectInstance.INFINITE_DURATION) {
            player.removeEffect(effect);
            player.addEffect(new MobEffectInstance(effect, MobEffectInstance.INFINITE_DURATION, 0));
        }
    }
}
