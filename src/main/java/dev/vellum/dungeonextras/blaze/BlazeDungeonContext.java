package dev.vellum.dungeonextras.blaze;

import java.util.function.BooleanSupplier;

final class BlazeDungeonContext<W> {
    private static final String MORT_START = "[NPC] Mort: Here, I found this map when I first entered the dungeon.";
    private static final String DUNGEON_POTIONS = "You can no longer consume or splash any potions during the remainder of this Dungeon run!";
    private W confirmedDungeon;

    void observeChat(W world, String message) {
        String line = message.strip();
        if (line.equals(MORT_START) || line.equals(DUNGEON_POTIONS)) {
            confirmedDungeon = world;
        } else if (line.startsWith("Sending to server ") && line.endsWith("...")) {
            clear();
        }
    }

    boolean active(W world, boolean testing, boolean dungeonEnabled, BooleanSupplier dungeonSidebar) {
        return testing || dungeonEnabled && (world != null && world == confirmedDungeon || dungeonSidebar.getAsBoolean());
    }

    void clear() {
        confirmedDungeon = null;
    }
}
