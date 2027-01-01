package com.regalapples.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;

@Mixin(AbstractArrow.class)
public interface AbstractArrowAccessor {
    @Invoker("setPierceLevel")
    void regalapples$setPierceLevel(byte pierceLevel);

    @Invoker("isInGround")
    boolean regalapples$isInGround();

    @Accessor("baseDamage")
    double regalapples$getBaseDamage();
}
