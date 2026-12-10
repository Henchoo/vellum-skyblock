package dev.vellum.chat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PartyRejoinTest {
    @Test
    void kicksTheSenderOnlyWhenLocalPlayerLeadsAndInvitesAfterConfirmation() {
        var rejoin = new PartyRejoin();
        assertEquals("party list", rejoin.observe("§9Party > ♲ [MVP+] Alex: !67", "Host", 0));
        assertNull(rejoin.observe("Party > Other: !67", "Host", 1));
        assertEquals("party kick Alex", rejoin.observe(
                "----------------\nParty Members (3)\nParty Leader: §b[MVP+] Host ●\n----------------", "Host", 2));
        assertNull(rejoin.observe("Party > Other: Alex has been removed from the party.", "Host", 3));
        assertNull(rejoin.observe("Other has been removed from the party.", "Host", 4));
        assertEquals("party invite Alex", rejoin.observe("[MVP+] Alex has been removed from the party.", "Host", 5));
        assertNull(rejoin.observe("Alex has been removed from the party.", "Host", 6));
    }

    @Test
    void ignoresSelfOtherChannelsNonLeadersAndExpiredRequests() {
        var rejoin = new PartyRejoin();
        assertNull(rejoin.observe("Party > Host: !67", "Host", 0));
        assertNull(rejoin.observe("Guild > Alex: !67", "Host", 0));
        assertNull(rejoin.observe("Party > Alex: !67 please", "Host", 0));
        assertEquals("party list", rejoin.observe("Party > Alex: !67", "Host", 1));
        assertNull(rejoin.observe("Party Leader: Alex ●", "Host", 2));
        assertNull(rejoin.observe("Party Leader: Host ●", "Host", 3));
        assertEquals("party list", rejoin.observe("Party > Alex: !67", "Host", 4));
        assertNull(rejoin.observe("Party Leader: Host ●", "Host", 5_005));
        assertEquals("party list", rejoin.observe("Party > Alex: !67", "Host", 5_006));
        assertEquals("party kick Alex", rejoin.observe("Party Leader: Host ●", "Host", 5_007));
        assertNull(rejoin.observe("Alex has been removed from the party.", "Host", 10_008));
    }
}
