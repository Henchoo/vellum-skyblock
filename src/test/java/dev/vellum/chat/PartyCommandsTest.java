package dev.vellum.chat;

import dev.vellum.accessorypower.AccessoryPower;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class PartyCommandsTest {
    @Test
    void usesEachRandomPickForSleepRepliesInPartyChat() {
        var picks = List.of(18, 0, 18).iterator();
        java.util.function.IntUnaryOperator choose = bound -> {
            assertEquals(19, bound);
            return picks.next();
        };
        String last = "[Vellum] Good night to whoever is tapping out. The next Sea Emperor is tomorrow's problem.";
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
    void announcesBedtimeForTheNamedPlayerAndRejectsInvalidTargets() {
        var picks = List.of(0, 3).iterator();
        java.util.function.IntUnaryOperator choose = bound -> {
            assertEquals(8, bound);
            return picks.next();
        };
        assertEquals("[Vellum] RARE DROP! Sky_Player7 found a Legendary Pillow. Right-click to claim eight hours of sleep.",
                PartyCommands.reply("§9Party > §b[MVP+] Alex: !SlEeP   Sky_Player7 ", "0.3.19", choose));
        assertEquals("[Vellum] QUEST STARTED! Alex must find the bed before saying 'one more run' again.",
                PartyCommands.reply("Party > Alex: !sleep Alex", "0.3.19", choose));
        assertFalse(picks.hasNext());
        for (String invalid : List.of("Guild > Alex: !sleep Sam", "Party > Alex: !sleep Sam Pat",
                "Party > Alex: !sleep @Sam", "Party > Alex: !sleep abcdefghijklmnopq",
                "Party > Alex: !sleepover Sam", "Party > Alex: [Vellum] !sleep Sam")) {
            assertEquals("", PartyCommands.reply(invalid, "0.3.19", choose));
        }
    }

    @Test
    void appliesThePartyPrefixExactlyOnce() {
        assertEquals("[Vellum] Example", PartyCommands.formatReply("Example"));
        assertEquals("[Vellum] Example", PartyCommands.formatReply("[Vellum] Example"));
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
