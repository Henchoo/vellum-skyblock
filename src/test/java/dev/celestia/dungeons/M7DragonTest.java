package dev.celestia.dungeons;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class M7DragonTest {
    @Test
    void mapsFlameCueToEachDragonIncludingRangeEdges() {
        assertEquals(M7Dragon.POWER, M7Dragon.fromFlameCue(24, 19, 62, 20, 2, 3, 2, 0, 0, 0));
        assertEquals(M7Dragon.FLAME, M7Dragon.fromFlameCue(88, 19, 53, 20, 2, 3, 2, 0, 0, 0));
        assertEquals(M7Dragon.APEX, M7Dragon.fromFlameCue(23, 19, 97, 20, 2, 3, 2, 0, 0, 0));
        assertEquals(M7Dragon.ICE, M7Dragon.fromFlameCue(88, 19, 91, 20, 2, 3, 2, 0, 0, 0));
        assertEquals(M7Dragon.SOUL, M7Dragon.fromFlameCue(56, 19, 128, 20, 2, 3, 2, 0, 0, 0));
    }

    @Test
    void ignoresFlamesOutsideTheSpawnCuePattern() {
        assertNull(M7Dragon.fromFlameCue(56, 19, 129, 20, 2, 3, 2, 0, 0, 0));
        assertNull(M7Dragon.fromFlameCue(56.5, 19, 125, 20, 2, 3, 2, 0, 0, 0));
        assertNull(M7Dragon.fromFlameCue(56, 20, 125, 20, 2, 3, 2, 0, 0, 0));
        assertNull(M7Dragon.fromFlameCue(56, 19, 125, 1, 2, 3, 2, 0, 0, 0));
        assertNull(M7Dragon.fromFlameCue(56, 19, 125, 20, 2, 3, 2, 1, 0, 0));
        assertNull(M7Dragon.fromFlameCue(56, 19, 125, 20, 2, 3, 2, 0, 1, 0));
        assertNull(M7Dragon.fromFlameCue(56, 19, 125, 20, 2, 3, 2, 0, 0, 1));
    }

    @Test
    void witherKingIntroductionsStartPhaseAndTeamScoreEndsIt() {
        assertTrue(M7Dragon.phaseAfter("[BOSS] Wither King: You... again?", false));
        assertTrue(M7Dragon.phaseAfter("[BOSS] Wither King: Ohhh?", false));
        assertFalse(M7Dragon.phaseAfter("Party > Mage: [BOSS] Wither King: Ohhh?", false));
        assertTrue(M7Dragon.phaseAfter("Some other message", true));
        assertFalse(M7Dragon.phaseAfter("    Team Score: 304 (S+)", true));
    }

    @Test
    void identifiesPurpleHeadAndBothStackPositions() {
        assertEquals(M7Dragon.SOUL, M7Dragon.fromTexture("https://textures.minecraft.net/texture/"
                + "cad8cc982786fb4d40b0b6e64a41f0d9736f9c26affb898f4a7faea88ccf8997"));
        assertNull(M7Dragon.fromTexture("https://textures.minecraft.net/texture/unrelated"));
        assertEquals(2, M7Dragon.SOUL.stacks.size());
    }
}
