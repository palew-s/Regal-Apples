package com.regalapples;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Non-infusion status effects used by specific infusion rules.
 */
public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, RegalApples.MODID);

    /** Breach infusion's target debuff, mirroring Fire Aspect's burning damage. */
    public static final DeferredHolder<MobEffect, MobEffect> TETANUS =
            EFFECTS.register("tetanus", TetanusEffect::new);

    /** Density infusion's target vulnerability/weight mark. */
    public static final DeferredHolder<MobEffect, MobEffect> DENSITY_MARK =
            EFFECTS.register("density_mark", DensityMarkEffect::new);

    private ModEffects() {
    }
}
