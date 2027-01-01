package com.regalapples;

/**
 * Adapter contract for one enchantment -> infusion conversion.
 *
 * <p>The default fallback is {@link InfusionAdapters#UNADAPTED}: the infusion
 * buff is still shown with the enchantment's level and the apple's duration,
 * but it deliberately does nothing and never throws.</p>
 */
public interface InfusionAdapter {
    InfusionKind kind();

    UnadaptedCategory unadaptedCategory();

    default boolean isImplemented() {
        return kind().isImplemented();
    }
}
