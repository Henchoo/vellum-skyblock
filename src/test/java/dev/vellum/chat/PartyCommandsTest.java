package dev.vellum.chat;

import dev.vellum.accessorypower.AccessoryPower;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class PartyCommandsTest {
    @Test
    void helpListsOnlyEnabledReplyGroups() {
        assertEquals("[Vellum] !vhelp, !level, !glossy.",
                PartyCommands.helpReply(false, true, false, false, true, false, false));
    }

    @Test
    void usesEachRandomPickForSleepRepliesInPartyChat() {
        var picks = List.of(29, 0, 29).iterator();
        java.util.function.IntUnaryOperator choose = bound -> {
            assertEquals(30, bound);
            return picks.next();
        };
        String last = "[Vellum] The Traveling Zoo is closed. Even the Blue Whale has called it a night.";
        assertEquals(last, PartyCommands.reply("Party > Alex: !SlEeP ", "0.3.16", choose));
        assertEquals("[Vellum] Good night to whoever is logging off. The minions have the night shift.",
                PartyCommands.reply("Party > [MVP+] Sam: !sleep", "0.3.16", choose));
        assertEquals(last, PartyCommands.reply("Party > Alex: !sleep", "0.3.16", choose));
        assertFalse(picks.hasNext());
        assertEquals("", PartyCommands.reply("Guild > Alex: !sleep", "0.3.16"));
        assertEquals("", PartyCommands.reply("Party > Alex: !sleep please Alex", "0.3.16"));
        assertEquals("", PartyCommands.reply("Party > Alex: " + last, "0.3.16"));
    }

    @Test
    void offersThirtyDistinctRepliesForEachSleepCommand() {
        var general = new HashSet<String>();
        var targeted = new HashSet<String>();
        var sleep = new PartySleep();
        sleep.observe("Henchoo joined the party.", "Alex");
        for (int index = 0; index < 30; index++) {
            int pick = index;
            java.util.function.IntUnaryOperator choose = bound -> {
                assertEquals(30, bound);
                return pick;
            };
            String goodNight = PartyCommands.reply("Party > Alex: !sleep", "0.3.16", choose);
            String announcement = sleep.observe("Party > Alex: !sleep henc", "Alex", choose).partyMessage();
            assertTrue(goodNight.startsWith("[Vellum] "));
            assertTrue(announcement.startsWith("[Vellum] "));
            assertTrue(announcement.contains("Henchoo"));
            assertTrue(general.add(goodNight));
            assertTrue(targeted.add(announcement));
        }
    }

    @Test
    void recognizesNamedRequestsWithoutReplyingBeforeRosterLookup() {
        String message = "§9Party > §b[MVP+] Alex: !SlEeP   Sky_Player7 ";
        assertEquals("Sky_Player7", PartyCommands.sleepPrefix(message));
        assertEquals("", PartyCommands.reply(message, "0.3.19"));
        for (String invalid : List.of("Guild > Alex: !sleep Sam", "Party > Alex: !sleep Sam Pat",
                "Party > Alex: !sleep @Sam", "Party > Alex: !sleep abcdefghijklmnopq",
                "Party > Alex: !sleepover Sam", "Party > Alex: [Vellum] !sleep Sam")) {
            assertEquals("", PartyCommands.sleepPrefix(invalid));
        }
    }

    @Test
    void appliesThePartyPrefixExactlyOnce() {
        assertEquals("[Vellum] Example", PartyCommands.formatReply("Example"));
        assertEquals("[Vellum] Example", PartyCommands.formatReply("[Vellum] Example"));
        assertEquals("[Vellum] Example", PartyCommands.formatReply("example"));
        assertEquals("[Vellum] Example", PartyCommands.formatReply("[Vellum] [vellum] example"));
        assertEquals("[Vellum] !vhelp", PartyCommands.formatReply("!vhelp"));
    }

    @Test
    void recognizesExactPartyPowerRequestsAndFormatsTheFallback() {
        assertTrue(PartyCommands.requestsMagicalPower("Party > Alex: !MP "));
        assertFalse(PartyCommands.requestsMagicalPower("Guild > Alex: !mp"));
        assertFalse(PartyCommands.requestsMagicalPower("Party > Alex: !mp please"));
        assertEquals("[Vellum] Magical Power: 1234", PartyCommands.profilePowerReply(1234));
        var power = AccessoryPower.fromSummary("Total: 1,234 Magical Power");
        String reply = PartyCommands.magicalPowerReply(Optional.of(new AccessoryPower.Reading(power.orElseThrow(), "Maxwell")));
        assertEquals("[Vellum] Magical Power: 1234 - Maxwell", reply);
        assertFalse(PartyCommands.requestsMagicalPower("Party > Alex: " + reply));
        assertEquals("[Vellum] Magical Power: 0 - Accessory Bag",
                PartyCommands.magicalPowerReply(Optional.of(new AccessoryPower.Reading(0, "Accessory Bag"))));
        assertEquals("[Vellum] Magical Power: unavailable (open the Accessory Bag or Maxwell's menu)",
                PartyCommands.magicalPowerReply(Optional.empty()));
    }

    @Test
    void recognizesPartyChangesWithoutTreatingChatAsAChange() {
        assertTrue(PartyCommands.changesParty("You left the party."));
        assertTrue(PartyCommands.changesParty("-----\nYou joined [MVP+] Alex's party.\n-----"));
        assertTrue(PartyCommands.changesParty("You have been kicked from the party."));
        assertTrue(PartyCommands.changesParty("§a[VIP] Alex §ehas disbanded the party!"));
        assertFalse(PartyCommands.changesParty("Party > Alex: You left the party."));
        assertFalse(PartyCommands.changesParty("Party > Alex: Dave has disbanded the party!"));
    }

    @Test
    void repliesOnlyToAnExactPartyRequest() {
        String reply = PartyCommands.reply("§9Party > §b[MVP+] Alex: !VHELP ", "0.3.2");
        assertEquals("[Vellum] !vhelp, !vellum, !level, !mp, !sleep [Name], !glossy, !minerals, "
                + "!<Slayer drop> (!warden, !judge, !overflux), !since <drop>.", reply);
        assertEquals("", PartyCommands.reply("Guild > Alex: !vhelp", "0.3.2"));
        assertEquals("", PartyCommands.reply("Party > Alex: !vhelp please", "0.3.2"));
        assertEquals("", PartyCommands.reply("Party > Alex: " + reply, "0.3.2"));
    }

    @Test
    void reportsTheSuppliedVersionForAnExactPartyRequest() {
        String version = "1.2.3-test";
        String reply = PartyCommands.reply("§9Party > §b[MVP+] Alex: !VeLluM ", version);
        assertEquals("[Vellum] Version " + version, reply);
        assertEquals("", PartyCommands.reply("Guild > Alex: !vellum", version));
        assertEquals("", PartyCommands.reply("Party > Alex: !vellum please", version));
        assertEquals("", PartyCommands.reply("Party > Alex: " + reply, version));
    }
}
