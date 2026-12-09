package dev.celestia.client;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.TextColor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MiningFiestaClientTest {
    @Test
    void formatsLocalTotalsLikeTheBurrowCommand() {
        var glossy = MiningFiestaClient.totalLine("Glossy Gemstones", 1003);
        assertEquals("[Celestia] Glossy Gemstones: 1,003", glossy.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GOLD), glossy.getStyle().getColor());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GRAY), glossy.getSiblings().getFirst().getStyle().getColor());
        assertEquals("[Celestia] Refined Minerals: 0", MiningFiestaClient.totalLine("Refined Minerals", 0).getString());
    }
}
