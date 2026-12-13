package dev.vellum.chat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PartySleepTest {
    private static final String LOCAL = "LocalPlayer";

    @Test
    void learnsExplicitLeadershipAndClearsItWhenThePartyEnds() {
        var party = new PartySleep();
        party.observe("[MVP+] LocalPlayer invited Alex to the party! They have 60 seconds to accept.", LOCAL);
        assertFalse(party.isLeader(LOCAL));
        party.observe("You have joined [MVP+] Alex's party!", LOCAL);
        assertTrue(party.isLeader("alex"));
        party.observe("The party was transferred to [MVP+] LocalPlayer by Alex", LOCAL);
        assertTrue(party.isLeader(LOCAL));
        assertFalse(party.isLeader("Alex"));
        party.observe("The party was transferred to Alex because [MVP+] LocalPlayer left", LOCAL);
        assertFalse(party.isLeader(LOCAL));
        assertFalse(party.isLeader("Alex"));
        party.observe("""
                Party Members (2)
                Party Leader: [MVP+] LocalPlayer ●
                Party Members: Alex ●
                ------------------------------------
                """, LOCAL);
        assertTrue(party.isLeader(LOCAL));
        party.observe("LocalPlayer has disbanded the party!", LOCAL);
        assertFalse(party.isLeader(LOCAL));
    }

    @Test
    void learnsQuietMembersFromJoinNoticesAndTheSenderFromPartyChat() {
        var sleep = new PartySleep();
        assertEquals("", sleep.observe("You have joined [MVP+] Alex's party!", LOCAL));
        assertEquals("", sleep.observe("You'll be partying with: [VIP] Henchoo, Sam", LOCAL));
        assertEquals("[Vellum] RARE DROP! Henchoo found a Legendary Pillow. Right-click to claim eight hours of sleep.",
                sleep.observe("Party > [VIP] Taylor: !sleep HEN", LOCAL, bound -> 0));
        assertTrue(sleep.observe("Party > Alex: !sleep tay", LOCAL, bound -> 0).contains("Taylor found"));
        assertTrue(sleep.observe("Party > Alex: !sleep loc", LOCAL, bound -> 0).contains("LocalPlayer found"));
    }

    @Test
    void learnsJoinsAndResolvesOnlyKnownPartyMembers() {
        var sleep = new PartySleep();
        sleep.observe("Party Finder > Henchoo joined the dungeon group! (Mage Level 40)", LOCAL);
        sleep.observe("[VIP+] Henry joined the party.", LOCAL);
        sleep.observe("[MVP+] Hen joined the party.", LOCAL);
        sleep.observe("Guild > outsider: Hi", LOCAL);
        assertTrue(sleep.observe("Party > Alex: !sleep hen", LOCAL, bound -> 3).contains("Hen must"));
        assertEquals("[Vellum] More than one known party member matches he. Try a longer name.",
                sleep.observe("Party > Alex: !sleep he", LOCAL));
        assertEquals("[Vellum] No known party member matches outsider.",
                sleep.observe("Party > Alex: !sleep outsider", LOCAL));
    }

    @Test
    void removesDepartedMembersAndClearsThePreviousPartyOnJoiningAnother() {
        for (String removal : new String[]{
                "[VIP+] Henchoo has left the party.",
                "Kicked [VIP+] Henchoo because they were offline.",
                "[VIP+] Henchoo was removed from your party because they disconnected.",
                "The party was transferred to [MVP+] Alex because [VIP+] Henchoo left"}) {
            var sleep = new PartySleep();
            sleep.observe("Party > Henchoo: Hi", LOCAL);
            sleep.observe(removal, LOCAL);
            assertEquals("[Vellum] No known party member matches henc.",
                    sleep.observe("Party > Alex: !sleep henc", LOCAL));
        }

        var sleep = new PartySleep();
        sleep.observe("Party > Henchoo: Hi", LOCAL);
        sleep.observe("You have joined [MVP+] Sam's party!", LOCAL);
        assertEquals("[Vellum] No known party member matches henc.",
                sleep.observe("Party > Sam: !sleep henc", LOCAL));
        assertTrue(sleep.observe("Party > Alex: !sleep sam", LOCAL, bound -> 0).contains("Sam found"));
        sleep.observe("You have been kicked from the party by [MVP+] Sam", LOCAL);
        assertEquals("[Vellum] No known party member matches sam.",
                sleep.observe("Party > Alex: !sleep sam", LOCAL));
    }

    @Test
    void canLearnFromAManuallyDisplayedRosterAndIgnoresAnInterruptedSnapshot() {
        var sleep = new PartySleep();
        sleep.observe("Party Members (2)\nParty Leader: [MVP+] LocalPlayer ●\nParty Members: [VIP+] Henchoo ●", LOCAL);
        sleep.observe("Kicked [VIP+] Henchoo because they were offline.", LOCAL);
        sleep.observe("------------------------------------", LOCAL);
        assertEquals("[Vellum] No known party member matches henc.",
                sleep.observe("Party > Alex: !sleep henc", LOCAL));

        sleep.observe("""
                ------------------------------------
                Party Members (3)

                Party Leader: [MVP+] LocalPlayer ●
                Party Moderators: [VIP] Henchoo ●
                Party Members: §b[MVP+] Alex ●
                ------------------------------------
                """, LOCAL);
        assertTrue(sleep.observe("Party > Alex: !sleep henc", LOCAL, bound -> 0).contains("Henchoo found"));
    }
}
