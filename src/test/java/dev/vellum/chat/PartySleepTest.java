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
        sleep.observe("You have joined [MVP+] Alex's party!", LOCAL);
        sleep.observe("You'll be partying with: [VIP] Henchoo, Sam", LOCAL);
        sleep.observe("Party > [VIP] Taylor: Hi", LOCAL);
        assertEquals("[Vellum] RARE DROP! Henchoo found a Legendary Pillow. Right-click to claim eight hours of sleep.",
                sleep.observe("Party > [VIP] LocalPlayer: !sleep HEN", LOCAL, bound -> 0).partyMessage());
        assertTrue(sleep.observe("Party > LocalPlayer: !sleep tay", LOCAL, bound -> 0).partyMessage().contains("Taylor found"));
        assertTrue(sleep.observe("Party > LocalPlayer: !sleep loc", LOCAL, bound -> 0).partyMessage().contains("LocalPlayer found"));
    }

    @Test
    void picksTheFirstKnownMatchEvenWhenALaterNameMatchesExactly() {
        var sleep = new PartySleep();
        sleep.observe("Party Finder > Henchoo joined the dungeon group! (Mage Level 40)", LOCAL);
        sleep.observe("[VIP+] Henry joined the party.", LOCAL);
        sleep.observe("[MVP+] Hen joined the party.", LOCAL);
        var reply = sleep.observe("Party > LocalPlayer: !sleep hen", LOCAL, bound -> 3);
        assertTrue(reply.partyMessage().contains("Henchoo must"));
        assertEquals("", reply.localMessage());
        sleep.observe("Henchoo has left the party.", LOCAL);
        assertTrue(sleep.observe("Party > LocalPlayer: !sleep hen", LOCAL, bound -> 3).partyMessage().contains("Henry must"));
    }

    @Test
    void showsMissesOnlyToTheSenderAndNeverInPartyChat() {
        var sleep = new PartySleep();
        sleep.observe("Guild > outsider: Hi", LOCAL);
        assertEquals(new PartySleep.Reply("", ""), sleep.observe("Party > Alex: !sleep outsider", LOCAL));
        assertEquals(new PartySleep.Reply("", "[Vellum] No known party member matches outsider."),
                sleep.observe("Party > [VIP] localplayer: !sleep outsider", LOCAL));
    }

    @Test
    void onlyTheSenderClientRepliesEvenWhenTheRecipientAlsoUsesVellum() {
        var sender = new PartySleep();
        var recipient = new PartySleep();
        sender.observe("Henchoo joined the party.", LOCAL);
        String request = "Party > LocalPlayer: !sleep henc";
        assertTrue(sender.observe(request, LOCAL, bound -> 0).partyMessage().contains("Henchoo found"));
        assertEquals(new PartySleep.Reply("", ""), recipient.observe(request, "Henchoo"));
        assertTrue(recipient.knownMembers().contains(LOCAL));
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
                    sleep.observe("Party > LocalPlayer: !sleep henc", LOCAL).localMessage());
        }

        var sleep = new PartySleep();
        sleep.observe("Party > Henchoo: Hi", LOCAL);
        sleep.observe("You have joined [MVP+] Sam's party!", LOCAL);
        assertEquals("[Vellum] No known party member matches henc.",
                sleep.observe("Party > LocalPlayer: !sleep henc", LOCAL).localMessage());
        assertTrue(sleep.observe("Party > LocalPlayer: !sleep sam", LOCAL, bound -> 0).partyMessage().contains("Sam found"));
        sleep.observe("You have been kicked from the party by [MVP+] Sam", LOCAL);
        assertEquals("[Vellum] No known party member matches sam.",
                sleep.observe("Party > LocalPlayer: !sleep sam", LOCAL).localMessage());
    }

    @Test
    void canLearnFromAManuallyDisplayedRosterAndIgnoresAnInterruptedSnapshot() {
        var sleep = new PartySleep();
        sleep.observe("Party Members (2)\nParty Leader: [MVP+] LocalPlayer ●\nParty Members: [VIP+] Henchoo ●", LOCAL);
        sleep.observe("Kicked [VIP+] Henchoo because they were offline.", LOCAL);
        sleep.observe("------------------------------------", LOCAL);
        assertEquals("[Vellum] No known party member matches henc.",
                sleep.observe("Party > LocalPlayer: !sleep henc", LOCAL).localMessage());

        sleep.observe("""
                ------------------------------------
                Party Members (3)

                Party Leader: [MVP+] LocalPlayer ●
                Party Moderators: [VIP] Henchoo ●
                Party Members: §b[MVP+] Alex ●
                ------------------------------------
                """, LOCAL);
        assertTrue(sleep.observe("Party > LocalPlayer: !sleep henc", LOCAL, bound -> 0).partyMessage().contains("Henchoo found"));
    }
}
