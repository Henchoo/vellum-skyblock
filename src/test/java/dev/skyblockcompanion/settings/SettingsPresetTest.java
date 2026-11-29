package dev.skyblockcompanion.settings;

import dev.skyblockcompanion.chatcopy.ChatCopyOption;
import dev.skyblockcompanion.helditem.HeldItemOption;
import dev.skyblockcompanion.modelscale.ModelScales;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsPresetTest {
    private static final String SCALE_FAVORITE = "screen.skyblock_companion.settings.player_sizing.self";
    private static final String CHAT_FAVORITE = "screen.skyblock_companion.chat.search";

    @Test
    void switchesBetweenSavedPresetsAndKeepsDeletionAcrossReloads(@TempDir Path directory) throws IOException {
        var profile = new Profile(directory);
        Path path = directory.resolve("vellum-presets.properties");
        var saved = new SavedPresets(path);
        String normal = profile.preset.copyCode();
        profile.scales.set(ModelScales.Target.SELF, 135);
        String larger = profile.preset.copyCode();
        assertTrue(saved.add("Normal", normal));
        assertTrue(saved.add("Larger / test", larger));
        assertFalse(saved.add("normal", larger));

        var reloaded = new SavedPresets(path);
        var entries = reloaded.read();
        assertEquals(List.of("Larger / test", "Normal"), reloaded.names(entries));
        profile.preset.readCode(entries.getProperty("Normal")).run();
        assertEquals(100, profile.scales.get(ModelScales.Target.SELF));
        profile.preset.readCode(entries.getProperty("Larger / test")).run();
        assertEquals(135, profile.scales.get(ModelScales.Target.SELF));

        reloaded.delete("Larger / test");
        var afterDeletion = new SavedPresets(path).read();
        assertEquals(List.of("Normal"), reloaded.names(afterDeletion));
        assertEquals(normal, afterDeletion.getProperty("Normal"));
        assertEquals(135, profile.scales.get(ModelScales.Target.SELF));
    }

    @Test
    void builtInPresetAppliesOnlyWhenLoaded(@TempDir Path directory) {
        var profile = new Profile(directory);
        String original = profile.preset.copyCode();
        Runnable load = profile.preset.readCode(SettingsPreset.BUILT_IN_CODE);
        assertEquals(original, profile.preset.copyCode());

        load.run();
        assertEquals(61, profile.scales.get(ModelScales.Target.SELF));
        assertEquals(25, profile.items.get(HeldItemOption.YAW));
        assertEquals(35, profile.chat.get(ChatCopyOption.DUPLICATE_DISTANCE));
        assertTrue(profile.favorites.contains("screen.skyblock_companion.held_item.swing"));
    }

    @Test
    void copiesAllSettingsAndReplacesFavorites(@TempDir Path directory) throws IOException {
        var sender = new Profile(directory.resolve("sender"));
        sender.scales.set(ModelScales.Target.SELF, 135);
        sender.items.set(HeldItemOption.YAW, -70);
        sender.chat.set(ChatCopyOption.DUPLICATE_DISTANCE, 27);
        sender.chat.set(ChatCopyOption.TABS, 0);
        sender.favorites.toggle(SCALE_FAVORITE);

        Path recipientPath = directory.resolve("recipient");
        var recipient = new Profile(recipientPath);
        recipient.favorites.toggle(CHAT_FAVORITE);
        String code = sender.preset.copyCode();
        Runnable apply = recipient.preset.readCode(" " + code + "\n");
        assertTrue(recipient.favorites.contains(CHAT_FAVORITE));
        apply.run();
        recipient.save();

        var reloaded = new Profile(recipientPath);
        assertEquals(135, reloaded.scales.get(ModelScales.Target.SELF));
        assertEquals(-70, reloaded.items.get(HeldItemOption.YAW));
        assertEquals(27, reloaded.chat.get(ChatCopyOption.DUPLICATE_DISTANCE));
        assertEquals(0, reloaded.chat.get(ChatCopyOption.TABS));
        assertTrue(reloaded.favorites.contains(SCALE_FAVORITE));
        assertFalse(reloaded.favorites.contains(CHAT_FAVORITE));
        assertEquals(code, reloaded.preset.copyCode());
    }

    @Test
    void loadsLegacyPresetWithDynamicPosition(@TempDir Path directory) {
        var profile = new Profile(directory);
        profile.chat.set(ChatCopyOption.TABS, 0);
        String payload = new String(Base64.getUrlDecoder().decode(profile.preset.copyCode().substring("VELLUM1:".length())),
                StandardCharsets.UTF_8);
        String legacy = payload.replace("chat.TABS=0", "chat.DYNAMIC_POSITION=1")
                + "favorite=chat.dynamic_position\n";
        profile.preset.readCode("VELLUM1:" +
                Base64.getUrlEncoder().encodeToString(legacy.getBytes(StandardCharsets.UTF_8))).run();
        assertEquals(1, profile.chat.get(ChatCopyOption.TABS));
        assertFalse(profile.favorites.hasFavorites());
    }

    @Test
    void rejectsInvalidCodesWithoutApplyingAnyChanges(@TempDir Path directory) {
        var profile = new Profile(directory);
        String original = profile.preset.copyCode();
        String payload = new String(Base64.getUrlDecoder().decode(original.substring(original.indexOf(':') + 1)),
                StandardCharsets.UTF_8);
        String outOfRange = payload.replaceFirst("scale.SELF=100", "scale.SELF=80")
                .replaceFirst("scale.PLAYERS=100", "scale.PLAYERS=999");
        assertThrows(IllegalArgumentException.class, () -> profile.preset.readCode("copied chat message"));
        assertThrows(IllegalArgumentException.class, () -> profile.preset.readCode(original.substring(0, 30)));
        assertThrows(IllegalArgumentException.class, () -> profile.preset.readCode("VELLUM1:" +
                Base64.getUrlEncoder().encodeToString(outOfRange.getBytes(StandardCharsets.UTF_8))));
        assertEquals(original, profile.preset.copyCode());
    }

    private static final class Profile {
        private final ModelScales scales;
        private final IntegerSettings<HeldItemOption> items;
        private final IntegerSettings<ChatCopyOption> chat;
        private final SettingFavorites favorites;
        private final SettingsPreset preset;

        private Profile(Path directory) {
            scales = new ModelScales(directory.resolve("scales.properties"));
            items = new IntegerSettings<>(directory.resolve("items.properties"), HeldItemOption.class);
            chat = new IntegerSettings<>(directory.resolve("chat.properties"), ChatCopyOption.class);
            favorites = new SettingFavorites(directory.resolve("favorites.txt"));
            preset = new SettingsPreset(scales, items, chat, favorites);
        }

        private void save() throws IOException {
            scales.save();
            items.save();
            chat.save();
            favorites.save();
        }
    }
}
