package com.regalapples.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.regalapples.AppleData;
import com.regalapples.AppleEnchanting;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin {
    @Shadow
    @Final
    private RandomSource random;

    @Shadow
    @Final
    private DataSlot enchantmentSeed;

    /**
     * Golden apples may be enchanted again even after they already carry
     * enchantments, which lets players build up conflicting combinations over
     * several table uses. Other items keep vanilla's empty-enchantments rule.
     */
    @Redirect(
            method = "slotsChanged",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;isEnchantable()Z"))
    private boolean regalapples$allowGoldenAppleReenchanting(ItemStack stack) {
        return AppleData.isApple(stack) || stack.isEnchantable();
    }

    /**
     * Replaces the table's candidate selection for golden apples. The vanilla
     * selection is limited to the in_enchanting_table tag, the enchantment's
     * primary-items set and mutual-exclusion checks; golden apples ignore all
     * three and may receive any enchantment in the registry.
     */
    @Inject(method = "getEnchantmentList", at = @At("HEAD"), cancellable = true)
    private void regalapples$selectAllEnchantmentsForGoldenApples(
            HolderGetter.Provider registryAccess,
            ItemStack stack,
            int slot,
            int enchantmentCost,
            CallbackInfoReturnable<List<EnchantmentInstance>> cir) {
        if (!AppleData.isApple(stack)) {
            return;
        }

        this.random.setSeed(this.enchantmentSeed.get() + slot);
        if (registryAccess.lookupOrThrow(Registries.ENCHANTMENT) instanceof Registry<Enchantment> registry) {
            cir.setReturnValue(AppleEnchanting.selectEnchantment(this.random, stack, enchantmentCost, registry));
        }
    }
}
