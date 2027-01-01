package com.regalapples;

/**
 * The implementation status of one infusion adapter.
 */
public enum InfusionKind {
    EXTRA_INDEPENDENT_HIT(true),
    VIRTUAL_LEVEL_MERGE(true),
    OUTERMOST_MULTIPLIER(true),
    SPECIAL_RULE(true),
    UNADAPTED(false);

    private final boolean implemented;

    InfusionKind(boolean implemented) {
        this.implemented = implemented;
    }

    public boolean isImplemented() {
        return implemented;
    }
}
