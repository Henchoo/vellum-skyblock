package dev.vellum.chat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PartyCommandsTest {
    @Test
    void repliesOnlyToAnExactPartyRequest() {
        String reply = PartyCommands.reply("§9Party > §b[MVP+] Alex: !VHELP ", "0.3.2");
        assertEquals("[Vellum] !vhelp, !vellum, !level, !glossy, !minerals, "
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
