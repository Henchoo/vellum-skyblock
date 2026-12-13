package dev.vellum.chat;

import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PartySleepTest {
    private static final String ROSTER = """
            ------------------------------------
            Party Members (4)

            Party Leader: [MVP+] Alex ●
            Party Moderators: [VIP] Hen ●
            Party Members: §a[VIP+] Henchoo ● §cHenry ●
            ------------------------------------ (x2)
            """;

    @Test
    void waitsForTheWholeRosterAndResolvesUniquePrefixesIgnoringCase() {
        var sleep = new PartySleep();
        assertTrue(sleep.observe("Party > Alex: !sleep HENC", 1).requestRoster());
        assertEquals(List.of(), sleep.observe("Party Members (3)", 2).replies());
        assertEquals(List.of(), sleep.observe("Party Leader: [MVP+] Alex ●", 3).replies());
        assertEquals(List.of(), sleep.observe("Party Members: [VIP] Henchoo ● Sam ●", 4).replies());
        assertEquals(List.of("[Vellum] RARE DROP! Henchoo found a Legendary Pillow. Right-click to claim eight hours of sleep."),
                sleep.observe("------------------------------------", 5, bound -> 0).replies());
    }

    @Test
    void prefersExactNamesAndAsksForMoreLettersOnlyWhenNeeded() {
        var sleep = new PartySleep();
        assertTrue(sleep.observe("Party > Alex: !sleep hen", 1).requestRoster());
        assertFalse(sleep.observe("Party > Alex: !sleep he", 2).requestRoster());
        assertFalse(sleep.observe("Party > Alex: !sleep Steve", 3).requestRoster());
        assertEquals(List.of("[Vellum] QUEST STARTED! Hen must find the bed before saying 'one more run' again.",
                        "[Vellum] More than one party member matches he. Try a longer name.",
                        "[Vellum] No party member matches steve."),
                sleep.observe(ROSTER, 4, bound -> 3).replies());
    }

    @Test
    void ignoresStaleOrIncompleteRostersAndCancelsWhenThePartyChanges() {
        var sleep = new PartySleep();
        assertFalse(sleep.observe("Guild > Alex: !sleep hen", 0).requestRoster());
        assertTrue(sleep.observe("Party > Alex: !sleep hen", 1).requestRoster());
        assertEquals(List.of(), sleep.observe(ROSTER, 5_001).replies());
        assertTrue(sleep.observe("Party > Alex: !sleep hen", 5_002).requestRoster());
        assertEquals(List.of(), sleep.observe(ROSTER.replace("Members (4)", "Members (5)"), 5_003).replies());
        assertTrue(sleep.observe("Party > Alex: !sleep hen", 5_004).requestRoster());
        sleep.observe("You have been kicked from the party by [MVP+] Alex", 5_005);
        assertEquals(List.of(), sleep.observe(ROSTER, 5_006).replies());
        assertTrue(sleep.observe("Party > Alex: !sleep hen", 5_007).requestRoster());
    }

    @Test
    void dropsInFlightRostersWhenAMemberLeavesBeforeTheClosingLine() {
        for (String removal : List.of("Kicked [VIP+] Henchoo because they were offline.",
                "[VIP+] Henchoo was removed from your party because they disconnected.",
                "The party was transferred to [MVP+] Alex because [VIP+] Henchoo left")) {
            var sleep = new PartySleep();
            assertTrue(sleep.observe("Party > Alex: !sleep henc", 1).requestRoster());
            sleep.observe("Party Members (2)\nParty Leader: [MVP+] Alex ●\nParty Members: [VIP+] Henchoo ●", 2);
            sleep.observe(removal, 3);
            assertEquals(List.of(), sleep.observe("------------------------------------", 4).replies());
        }
    }
}
