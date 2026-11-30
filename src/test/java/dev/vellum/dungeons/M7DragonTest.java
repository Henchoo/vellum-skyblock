package dev.vellum.dungeons;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class M7DragonTest {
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
