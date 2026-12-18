package dev.vellum.dungeonextras.blaze;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BlazeDungeonContextTest {
    @Test
    void turningOffTestModeKeepsTheLiveHighlightInTheCurrentDungeon() {
        var context = new BlazeDungeonContext<Object>();
        Object dungeon = new Object();
        Object outside = new Object();
        context.observeChat(dungeon, "[NPC] Mort: Here, I found this map when I first entered the dungeon.");

        assertTrue(context.active(dungeon, true, true, () -> false));
        assertTrue(context.active(dungeon, false, true, () -> false));
        assertFalse(context.active(dungeon, false, false, () -> true));
        assertTrue(context.active(outside, true, false, () -> false));
        assertFalse(context.active(outside, false, true, () -> false));

        context.observeChat(dungeon, "Sending to server mini147A...");
        assertFalse(context.active(dungeon, false, true, () -> false));
        context.observeChat(dungeon, "You can no longer consume or splash any potions during the remainder of this Dungeon run!");
        assertTrue(context.active(dungeon, false, true, () -> false));

        context.clear();
        assertFalse(context.active(dungeon, false, true, () -> false));
        assertTrue(context.active(dungeon, false, true, () -> true));
    }

    @Test
    void partyChatCannotConfirmADungeon() {
        var context = new BlazeDungeonContext<Object>();
        Object world = new Object();
        context.observeChat(world, "Party > player: [NPC] Mort: Here, I found this map when I first entered the dungeon.");
        assertFalse(context.active(world, false, true, () -> false));
    }
}
