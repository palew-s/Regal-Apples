package com.regalapples;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Event-driven "Wang Bu Jian Wang" check.
 *
 * <p>Each call scans a single logical container once. Conversion writes the
 * replacement stacks straight into the container, so no movement event is
 * fired recursively. A re-entrancy guard is still kept as a hard safety net.</p>
 */
public final class ImmortalGuard {
    private static final ThreadLocal<Boolean> CHECKING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private ImmortalGuard() {
    }

    public static boolean isImmortal(ItemStack stack) {
        return !stack.isEmpty() && AppleData.isImmortal(stack);
    }

    public static boolean checkContainer(Container container, ServerPlayer actor, String reason) {
        if (container == null || CHECKING.get()) {
            return false;
        }
        if (actor != null && actor.level().isClientSide()) {
            return false;
        }

        CHECKING.set(Boolean.TRUE);
        try {
            int immortalCount = 0;
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                ItemStack stack = container.getItem(slot);
                if (isImmortal(stack)) {
                    immortalCount += stack.getCount();
                    if (immortalCount >= 2) {
                        break;
                    }
                }
            }
            if (immortalCount < 2) {
                return false;
            }

            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                ItemStack stack = container.getItem(slot);
                if (isImmortal(stack)) {
                    // "无附魔普通金苹果": vanilla golden apple, no components copied.
                    container.setItem(slot, new ItemStack(Items.GOLDEN_APPLE, stack.getCount()));
                }
            }
            container.setChanged();

            if (actor != null) {
                ModAdvancements.award(actor, ModAdvancements.KING_NOT_KING);
                RegalApples.LOGGER.debug("Immortal apple collision resolved in {} container for a player.", reason);
            } else {
                RegalApples.LOGGER.debug("Immortal apple collision resolved in {} container (no player actor).", reason);
            }
            return true;
        } finally {
            CHECKING.set(Boolean.FALSE);
        }
    }

    /**
     * Checks every distinct container represented by a menu plus the player's
     * merged inventory/equipment container. Must be called after the click has
     * been applied.
     */
    public static boolean checkMenuContainers(AbstractContainerMenu menu, ServerPlayer player, String reason) {
        if (menu == null || player == null) {
            return false;
        }

        boolean changed = false;
        Set<Container> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Slot slot : menu.slots) {
            Container container = slot.container;
            if (container == null || container == player.getInventory() || !visited.add(container)) {
                continue;
            }
            changed |= checkContainer(container, player, reason);
        }
        changed |= checkContainer(player.getInventory(), player, reason);
        return changed;
    }

    public static boolean checkPlayerInventory(ServerPlayer player, String reason) {
        return player != null && checkContainer(player.getInventory(), player, reason);
    }
}
