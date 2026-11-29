package dev.skyblockcompanion.settings;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingFavoritesTest {
    @Test
    void addingAndRemovingFavoritesSurvivesReload(@TempDir Path directory) throws IOException {
        Path path = directory.resolve("favorites.txt");
        var favorites = new SettingFavorites(path);
        assertFalse(favorites.hasFavorites());
        favorites.toggle("chat.search");
        favorites.toggle("chat");
        favorites.save();

        var reloaded = new SettingFavorites(path);
        assertTrue(reloaded.contains("chat.search"));
        assertTrue(reloaded.contains("chat"));
        reloaded.toggle("chat.search");
        reloaded.save();

        var afterRemoval = new SettingFavorites(path);
        assertFalse(afterRemoval.contains("chat.search"));
        assertTrue(afterRemoval.contains("chat"));
    }
}
