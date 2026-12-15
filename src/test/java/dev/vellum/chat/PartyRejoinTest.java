package dev.vellum.chat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PartyRejoinTest {
    @Test
    void disablingRejoinBlocksNewKicksAndCompletesAnExistingRejoin() {
        var rejoin = new PartyRejoin();
        assertNull(rejoin.observe("Party > Alex: !67", "Host", true, 0, false));
        assertEquals("party kick Alex", rejoin.observe("Party > Alex: !67", "Host", true, 1, true));
        rejoin.observe("Alex has been removed from the party.", "Host", true, 2, false);
        assertEquals("party invite Alex", rejoin.tick(true, 2_001));
        assertNull(rejoin.observe("Party > Alex: !67", "Host", true, 2_002, false));
    }

    @Test
    void nonLeaderCannotKickAndLossOfLeadershipCancelsTheInvite() {
        var rejoin = new PartyRejoin();
        assertNull(rejoin.observe("Party > Alex: !67", "Host", false, 0));
        assertEquals("party kick Alex", rejoin.observe("Party > Alex: !67", "Host", true, 1));
        rejoin.observe("Alex has been removed from the party.", "Host", true, 2);
        assertNull(rejoin.tick(false, 2_001));
        assertNull(rejoin.tick(true, 2_002));
    }

    @Test
    void kicksTheSenderDirectlyAndPacesTheInviteAfterConfirmation() {
        var rejoin = new PartyRejoin();
        assertEquals("party kick XxColdMoonxX", rejoin.observe(
                "§9Party §8> §b[MVP§4++§b] XxColdMoonxX§f: !67", "Henchoo", true, 0));
        assertNull(rejoin.observe("Party > Other: !67", "Henchoo", true, 1));
        assertNull(rejoin.observe("§b[MVP++] XxColdMoonxX has been removed from the party.", "Henchoo", true, 2));
        assertNull(rejoin.tick(true, 1_999));
        assertEquals("party invite XxColdMoonxX", rejoin.tick(true, 2_000));
        assertNull(rejoin.tick(true, 2_001));
    }

    @Test
    void ignoresSelfAndOtherChannelsAndRequiresMatchingRemoval() {
        var rejoin = new PartyRejoin();
        assertNull(rejoin.observe("Party > Host: !67", "Host", true, 0));
        assertNull(rejoin.observe("Guild > Alex: !67", "Host", true, 0));
        assertNull(rejoin.observe("Party > Alex: !67 please", "Host", true, 0));
        assertEquals("party kick Alex", rejoin.observe("Party > Alex: !67", "Host", true, 1));
        assertNull(rejoin.observe("Party > Other: Alex has been removed from the party.", "Host", true, 2));
        assertNull(rejoin.observe("Other has been removed from the party.", "Host", true, 3));
        assertNull(rejoin.tick(true, 2_001));
        assertNull(rejoin.observe("Alex has been removed from the party.", "Host", true, 2_002));
        assertEquals("party invite Alex", rejoin.tick(true, 2_002));
    }

    @Test
    void rejectedKickTimesOutAndCanBeRequestedAgain() {
        var rejoin = new PartyRejoin();
        assertEquals("party kick Alex", rejoin.observe("Party > Alex: !67", "Host", true, 0));
        assertNull(rejoin.observe("Woah slow down, you're doing that too fast!", "Host", true, 1));
        assertNull(rejoin.tick(true, 2_000));
        assertNull(rejoin.observe("Alex has been removed from the party.", "Host", true, 5_001));
        assertNull(rejoin.tick(true, 5_002));
        assertEquals("party kick Alex", rejoin.observe("Party > Alex: !67", "Host", true, 5_003));
        assertNull(rejoin.observe("Alex has been removed from the party.", "Host", true, 5_004));
        rejoin.reset();
        assertNull(rejoin.tick(true, 7_003));
    }
}
