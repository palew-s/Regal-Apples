package com.regalapples.mixin;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.regalapples.LuckOfTheSeaInfusion;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Luck of the Sea extra treasure roll.
 *
 * <p>NeoForge's ItemFishedEvent copies {@code items} into its own drop list, and
 * the vanilla spawn loop still iterates the original local list. Modifying
 * {@code event.getDrops()} therefore would not produce the item in the world.
 * Add the extra roll to the actual loot list returned by the fishing loot
 * table, before the event is constructed and before items are spawned.</p>
 */
@Mixin(FishingHook.class)
public abstract class FishingHookMixin {
    @Redirect(
            method = "retrieve",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"
            )
    )
    private ObjectArrayList<ItemStack> regalapples$luckOfTheSeaExtraTreasure(LootTable table, LootParams params) {
        ObjectArrayList<ItemStack> items = table.getRandomItems(params);
        FishingHook self = (FishingHook) (Object) this;
        Player owner = self.getPlayerOwner();
        if (owner != null) {
            ItemStack extra = LuckOfTheSeaInfusion.rollForCatch(owner, self);
            if (!extra.isEmpty()) {
                items.add(extra);
            }
        }
        return items;
    }
}
