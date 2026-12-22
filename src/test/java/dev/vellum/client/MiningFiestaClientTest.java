package dev.vellum.client;

import dev.vellum.chattabs.ChatChannel;
import dev.vellum.miningfiesta.MiningFiesta;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class MiningFiestaClientTest {
    @TempDir
    Path tempDirectory;

    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @ParameterizedTest
    @CsvSource({"!glossy, Glossy", "!minerals, Minerals"})
    void sendsExactlyOneVellumPrefixInPartyChat(String command, String label) {
        var connection = mock(ClientPacketListener.class);
        var tracker = new MiningFiesta(tempDirectory.resolve("fiesta.properties"));
        String partyMessage = ChatChannel.partyMessage("Party > Miner: " + command);

        PartyChat.reply(connection, tracker.reply(partyMessage, 1_800_000_000L));

        verify(connection).sendCommand("pchat [Vellum] " + label + ": 0");
    }

    @Test
    void formatsLocalTotalsLikeTheBurrowCommand() {
        var glossy = MiningFiestaClient.totalLine("Glossy Gemstones", 1003);
        assertEquals("[Vellum] Glossy Gemstones: 1,003", glossy.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GOLD), glossy.getStyle().getColor());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GRAY), glossy.getSiblings().getFirst().getStyle().getColor());
        assertEquals("[Vellum] Refined Minerals: 0", MiningFiestaClient.totalLine("Refined Minerals", 0).getString());
    }
}
