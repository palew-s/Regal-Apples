package com.regalapples;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class ModAdvancements {
    public static final Identifier KING_NOT_KING = RegalApples.id("king_not_king");
    public static final Identifier ONLY_YOUR_THIS_LIFE_SOUL = RegalApples.id("only_your_this_life_soul");

    public static final String IMPOSSIBLE_CRITERION = "impossible";

    private ModAdvancements() {
    }

    public static void award(ServerPlayer player, Identifier advancementId) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return;
        }
        AdvancementHolder holder = server.getAdvancements().get(advancementId);
        if (holder == null) {
            RegalApples.LOGGER.warn("Advancement {} was not loaded; cannot award it.", advancementId);
            return;
        }
        player.getAdvancements().award(holder, IMPOSSIBLE_CRITERION);
    }
}
