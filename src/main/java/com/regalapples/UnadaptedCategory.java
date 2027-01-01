package com.regalapples;

/**
 * Reserved groups for enchantments that do not have a behaviour adapter yet.
 * The adapter table already classifies vanilla enchantments into these groups,
 * so a later implementation only has to replace the adapter entry.
 */
public enum UnadaptedCategory {
    NONE("none"),
    TRIGGER_BEHAVIOR("trigger_or_behavior"),
    STATUS_ATTRIBUTE("status_or_attribute"),
    TOOL_FUNCTION("tool_function"),
    TRIDENT("trident"),
    SPECIAL_RULE("special_rule"),
    UNCLASSIFIED("unclassified");

    private final String id;

    UnadaptedCategory(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }
}
