package dev.celestia.miningfiesta;

import dev.celestia.chattabs.ChatChannel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MiningFiestaTest {
    private static final long ELECTION_CLOSE = Instant.parse("2026-12-11T07:15:00Z").getEpochSecond();

    @TempDir
    Path directory;

    @Test
    void reportsOwnSackDropsInPartyChatAndKeepsCountsAfterReload() throws Exception {
        Path file = directory.resolve("fiesta.properties");
        var fiesta = new MiningFiesta(file);
        long time = ELECTION_CLOSE - 120;
        fiesta.observeSackAdditions("""
                Added items:
                  +2 Glossy Gemstone (Mining Sack)
                  +1,003 Refined Mineral (Mining Sack)
                  +64 Mithril (Mining Sack)
                """, time, time - 30);
        fiesta.observeSackAdditions("Removed items:\n  -1 Glossy Gemstone (Mining Sack)", time, time);
        fiesta.observeSackAdditions("Added items:\n  +1 Glossy Gemstone (Mining Sack)", time, time);
        fiesta.observeSackAdditions("Added items:\n  +8 Glossy Gemstone (Mining Sack)", time, time - 61);

        var reloaded = new MiningFiesta(file);
        String glossy = ChatChannel.partyMessage("§9Party > §b[MVP+] Friend: !glossy");
        String minerals = ChatChannel.partyMessage("Party > Friend: !minerals");
        assertEquals("[celestia] glossy: 3", reloaded.reply(glossy, time));
        assertEquals("[celestia] minerals: 1003", reloaded.reply(minerals, time));
        assertEquals(new MiningFiesta.Summary(3, 1003), reloaded.summary(time));
    }

    @Test
    void answersAnotherPlayersPartyRequestWithoutTheScoreboard() throws Exception {
        Path file = directory.resolve("fiesta.properties");
        var fiesta = new MiningFiesta(file);
        long time = ELECTION_CLOSE - 120;
        String glossy = ChatChannel.partyMessage("§9Party §8> §b[MVP§4++§b] XxColdMoonxX§f: !glossy");
        String minerals = ChatChannel.partyMessage("Party > [MVP+] Henchoo: !minerals");
        assertEquals("[celestia] glossy: no saved total for this term", fiesta.reply(glossy, time, false));
        fiesta.observeSackAdditions("Added items:\n +3 Glossy Gemstone", time, time);

        var reloaded = new MiningFiesta(file);
        assertEquals("[celestia] glossy: 3", reloaded.reply(glossy, time, false));
        assertEquals("[celestia] minerals: 0", reloaded.reply(minerals, time, false));
        assertEquals(new MiningFiesta.Summary(0, 0), reloaded.summary(ELECTION_CLOSE));
        assertEquals("[celestia] glossy: no saved total for this term",
                reloaded.reply(glossy, ELECTION_CLOSE, false));
        assertEquals("", reloaded.reply(ChatChannel.partyMessage("Guild > Miner: !glossy"), time, false));
    }

    @Test
    void resetsBothCountersAtTheNextElection() throws Exception {
        Path file = directory.resolve("fiesta.properties");
        var fiesta = new MiningFiesta(file);
        fiesta.observeSackAdditions("Added items:\n +3 Glossy Gemstone\n +2 Refined Mineral",
                ELECTION_CLOSE - 1, ELECTION_CLOSE - 1);
        assertEquals("[celestia] glossy: 3", fiesta.reply("!glossy", ELECTION_CLOSE - 1));
        assertEquals(new MiningFiesta.Summary(0, 0), fiesta.summary(ELECTION_CLOSE));
        assertEquals("[celestia] glossy: 0", fiesta.reply("!glossy", ELECTION_CLOSE));
        assertEquals("[celestia] minerals: 0", fiesta.reply("!minerals", ELECTION_CLOSE));
        fiesta.observeSackAdditions("Added items:\n +1 Refined Mineral", ELECTION_CLOSE + 1, ELECTION_CLOSE + 1);
        var reloaded = new MiningFiesta(file);
        assertEquals("[celestia] glossy: 0", reloaded.reply("!glossy", ELECTION_CLOSE + 1));
        assertEquals("[celestia] minerals: 1", reloaded.reply("!minerals", ELECTION_CLOSE + 1));
    }

    @Test
    void ignoresOtherChannelsAndNonCommands() {
        var fiesta = new MiningFiesta(directory.resolve("fiesta.properties"));
        for (String message : new String[]{
                "Guild > Miner: !minerals",
                "Miner: !glossy",
                "Party > Miner: !glossy now",
                "Party > Miner: [celestia] glossy: 0"
        }) {
            assertEquals("", fiesta.reply(ChatChannel.partyMessage(message), ELECTION_CLOSE), message);
        }
    }
}
