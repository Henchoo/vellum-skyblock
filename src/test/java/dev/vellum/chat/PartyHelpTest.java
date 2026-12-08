package dev.vellum.chat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PartyHelpTest {
    @Test
    void repliesOnlyToAnExactPartyRequest() {
        String reply = PartyHelp.reply("§9Party > §b[MVP+] Alex: !VHELP ");
        assertEquals("[Vellum] Available party commands: !vhelp, !level, !glossy, !mineral, !minerals, "
                + "!<Slayer drop> (!warden, !heart, !judge, !overflux).", reply);
        assertEquals("", PartyHelp.reply("Guild > Alex: !vhelp"));
        assertEquals("", PartyHelp.reply("Party > Alex: !vhelp please"));
        assertEquals("", PartyHelp.reply("Party > Alex: " + reply));
    }
}
