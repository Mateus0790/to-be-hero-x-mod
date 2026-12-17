package dev.tobeherox.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;

/** Creates the tests' mock player (1.21.1: the game's own helper works). */
final class MockPlayers {
    private MockPlayers() {}

    @SuppressWarnings("removal")
    static ServerPlayer create(GameTestHelper helper) {
        return helper.makeMockServerPlayerInLevel();
    }
}
