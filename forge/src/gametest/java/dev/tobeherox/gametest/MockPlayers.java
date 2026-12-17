package dev.tobeherox.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Creates the tests' mock player. 1.20.1's GameTestHelper.makeMockServerPlayerInLevel gives the
 * player a connection with no channel, which Forge's login code dereferences. This is the same
 * player with the fix Minecraft 1.20.2 made: an embedded channel behind the connection.
 */
final class MockPlayers {
    private MockPlayers() {}

    static ServerPlayer create(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "test-mock-player"));
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player);
        return player;
    }
}
