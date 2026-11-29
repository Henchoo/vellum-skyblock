package dev.skyblockcompanion.chattabs;

import org.junit.jupiter.api.Test;

import static dev.skyblockcompanion.chattabs.ChatChannel.*;
import static org.junit.jupiter.api.Assertions.*;

class ChatChannelTest {
    @Test
    void recognizesHypixelChatHeadersWithRanksAndGuildTags() {
        assertTrue(PARTY.includes("§9Party > §b[MVP+] Alex: hello"));
        assertTrue(GUILD.includes("Guild > [VIP] Alex [Officer]: hello"));
        assertTrue(GUILD.includes("Guild > ♲ [MVP+] Alex [MARSH]: hello"));
        assertTrue(PARTY.includes("Party > [MVP+] ♲ Alex: hello"));
        assertTrue(PRIVATE.includes("From ♲ [MVP+] Alex: hello"));
        assertFalse(GUILD.includes("Guild > ♲ Alex joined the guild."));
        assertTrue(PRIVATE.includes("From [MVP++] Alex: hello"));
        assertTrue(PRIVATE.includes("To [VIP] Sam_123: hello"));
        assertFalse(GUILD.includes("Officer > [VIP] Alex: hello"));
        assertFalse(PRIVATE.includes("Alex: From Sam: hello"));
        assertFalse(PARTY.includes("Party > Alex joined the party."));
        assertFalse(PARTY.includes("Guild > Alex: Party > Sam: hello"));
        assertTrue(ALL.includes("You are not in a party."));
        assertTrue(ALL.includes("From Alex: hello"));
    }

    @Test
    void routesEachTabWithAnExplicitHypixelCommand() {
        assertEquals("/achat hello", ALL.prefix("") + "hello");
        assertEquals("/pchat hello", PARTY.prefix("") + "hello");
        assertEquals("/g chat hello", GUILD.prefix("") + "hello");
        assertEquals("/msg Alex_1 hello", PRIVATE.prefix("Alex_1") + "hello");
        assertTrue(isUsername("Alex_1"));
        assertFalse(isUsername("Alex hello"));
        assertFalse(isUsername("player_name_too_long"));
    }

    @Test
    void requiresBothTheHypixelHostAndSkyBlockScoreboard() {
        assertTrue(isSkyBlock("MC.HYPIXEL.NET.", "§6SKYBLOCK"));
        assertTrue(isSkyBlock("hypixel.net", "\uE067 §6SKYBLOCK \u2726"));
        assertFalse(isSkyBlock("hypixel.net", "SKYBLOCK LOBBY"));
        assertFalse(isSkyBlock("hypixel.net.example.org", "SKYBLOCK"));
        assertFalse(isSkyBlock("nothypixel.net", "SKYBLOCK"));
        assertFalse(isSkyBlock("mc.hypixel.net", "BED WARS"));
    }
}
