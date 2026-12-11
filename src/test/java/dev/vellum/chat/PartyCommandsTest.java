package dev.vellum.chat;

import dev.vellum.accessorypower.AccessoryPower;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PartyCommandsTest {
    @Test
    void appliesThePartyPrefixExactlyOnce() {
        assertEquals("[Vellum] Example", PartyCommands.formatReply("Example"));
        assertEquals("[Vellum] Example", PartyCommands.formatReply("[Vellum] Example"));
    }

    @Test
    void repliesWithTheObservedPowerInPartyChat() {
        assertTrue(AccessoryPower.isBag("(1/6) Accessory Bag"));
        var power = AccessoryPower.fromSummary("Total Accessory Power: 1,234");
        String reply = PartyCommands.reply("Party > Alex: !MP", "0.3.16", () -> power);
        assertEquals("[Vellum] Magical Power: 1234", reply);
        assertEquals("", PartyCommands.reply("Party > Alex: " + reply, "0.3.16", () -> power));
        assertEquals("", PartyCommands.reply("Guild > Alex: !mp", "0.3.16", () -> power));
        assertEquals("[Vellum] Magical Power: 0", PartyCommands.reply("Party > Alex: !mp", "0.3.16",
                () -> AccessoryPower.fromSummary("Magical Power: 0")));
        assertEquals("[Vellum] Magical Power: unavailable (enable the Accessory Bag tab widget or open your Accessory Bag)", PartyCommands.reply(
                "Party > Alex: !mp", "0.3.16", () -> AccessoryPower.fromSummary("+3 Accessory Power")));
    }

    @Test
    void repliesOnlyToAnExactPartyRequest() {
        String reply = PartyCommands.reply("§9Party > §b[MVP+] Alex: !VHELP ", "0.3.2", OptionalInt::empty);
        assertEquals("[Vellum] !vhelp, !vellum, !level, !mp, !glossy, !minerals, "
                + "!<Slayer drop> (!warden, !judge, !overflux), !since <drop>.", reply);
        assertEquals("", PartyCommands.reply("Guild > Alex: !vhelp", "0.3.2", OptionalInt::empty));
        assertEquals("", PartyCommands.reply("Party > Alex: !vhelp please", "0.3.2", OptionalInt::empty));
        assertEquals("", PartyCommands.reply("Party > Alex: " + reply, "0.3.2", OptionalInt::empty));
    }

    @Test
    void reportsTheSuppliedVersionForAnExactPartyRequest() {
        String version = "1.2.3-test";
        String reply = PartyCommands.reply("§9Party > §b[MVP+] Alex: !VeLluM ", version, OptionalInt::empty);
        assertEquals("[Vellum] Version " + version, reply);
        assertEquals("", PartyCommands.reply("Guild > Alex: !vellum", version, OptionalInt::empty));
        assertEquals("", PartyCommands.reply("Party > Alex: !vellum please", version, OptionalInt::empty));
        assertEquals("", PartyCommands.reply("Party > Alex: " + reply, version, OptionalInt::empty));
    }
}
