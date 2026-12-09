package dev.celestia.chat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PartyCommandsTest {
    @Test
    void repliesOnlyToAnExactPartyRequest() {
        String reply = PartyCommands.reply("§9Party > §b[MVP+] Alex: !CHELP ", "0.3.2");
        assertEquals("[Celestia] !chelp, !celestia, !level, !glossy, !minerals, "
                + "!<Slayer drop> (!warden, !judge, !overflux).", reply);
        assertEquals("", PartyCommands.reply("Guild > Alex: !chelp", "0.3.2"));
        assertEquals("", PartyCommands.reply("Party > Alex: !chelp please", "0.3.2"));
        assertEquals("", PartyCommands.reply("Party > Alex: " + reply, "0.3.2"));
    }

    @Test
    void reportsTheSuppliedVersionForAnExactPartyRequest() {
        String version = "1.2.3-test";
        String reply = PartyCommands.reply("§9Party > §b[MVP+] Alex: !CeLesTia ", version);
        assertEquals("[Celestia] Version " + version, reply);
        assertEquals("", PartyCommands.reply("Guild > Alex: !celestia", version));
        assertEquals("", PartyCommands.reply("Party > Alex: !celestia please", version));
        assertEquals("", PartyCommands.reply("Party > Alex: " + reply, version));
    }
}
