package com.regalapples.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.regalapples.CurseEvents;
import com.regalapples.ImmortalGuard;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;

/**
 * Covers every menu interaction in one place: normal clicks, shift-clicks,
 * number-key swaps, drags, crafting/anvil output pickup, etc.
 */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {
    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void regalapples$beforeClick(int slotId, int button, ContainerInput input,
                                         Player player, CallbackInfo ci) {
        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        if (CurseEvents.shouldBlockMenuClick(menu, player, slotId, button, input)) {
            ci.cancel();
        }
    }

    @Inject(method = "clicked", at = @At("RETURN"))
    private void regalapples$afterClick(int slotId, int button, ContainerInput input,
                                        Player player, CallbackInfo ci) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        boolean changed = ImmortalGuard.checkMenuContainers(menu, serverPlayer, "menu");
        // The post-click check now holds the "only once after movement" trigger.
        // If anything changed, make sure the client sees the replacement stacks.
        if (changed) {
            menu.broadcastChanges();
            serverPlayer.inventoryMenu.broadcastChanges();
        }
    }
}
