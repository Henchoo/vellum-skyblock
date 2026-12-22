package dev.vellum.settings;

import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.helditem.HeldItemOption;
import dev.vellum.modelscale.ModelScales;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsPresetTest {
    private static final String SCALE_FAVORITE = "screen.vellum.settings.player_sizing.self";
    private static final String CHAT_FAVORITE = "screen.vellum.chat.search";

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
        profile.chat.set(ChatCopyOption.COPY_SINGLE_LINE, 1);
        profile.chat.set(ChatCopyOption.CHAT_ARCHIVE, 0);
        profile.chat.set(ChatCopyOption.PARTY_COMMANDS, 0);
        String original = profile.preset.copyCode();
        Runnable load = profile.preset.readCode(SettingsPreset.BUILT_IN_CODE);
        assertEquals(original, profile.preset.copyCode());

        load.run();
        assertEquals(61, profile.scales.get(ModelScales.Target.SELF));
        assertEquals(25, profile.items.get(HeldItemOption.YAW));
        assertEquals(35, profile.chat.get(ChatCopyOption.DUPLICATE_DISTANCE));
        assertEquals(1, profile.chat.get(ChatCopyOption.COPY_SINGLE_LINE));
        assertEquals(0, profile.chat.get(ChatCopyOption.CHAT_ARCHIVE));
        assertEquals(0, profile.chat.get(ChatCopyOption.PARTY_COMMANDS));
        assertTrue(profile.favorites.contains("screen.vellum.held_item.swing"));
    }

    @Test
    void copiesAllSettingsAndReplacesFavorites(@TempDir Path directory) throws IOException {
        var sender = new Profile(directory.resolve("sender"));
        sender.scales.set(ModelScales.Target.SELF, 135);
        sender.items.set(HeldItemOption.YAW, -70);
        sender.chat.set(ChatCopyOption.DUPLICATE_DISTANCE, 27);
        sender.chat.set(ChatCopyOption.COPY_SINGLE_LINE, 1);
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
        assertEquals(1, reloaded.chat.get(ChatCopyOption.COPY_SINGLE_LINE));
        assertEquals(0, reloaded.chat.get(ChatCopyOption.TABS));
        assertTrue(reloaded.favorites.contains(SCALE_FAVORITE));
        assertFalse(reloaded.favorites.contains(CHAT_FAVORITE));
        assertEquals(code, reloaded.preset.copyCode());
    }

    @Test
    void legacyPetColorBecomesOpaqueAndNewPresetPreservesAlpha(@TempDir Path directory) {
        var profile = new Profile(directory);
        profile.chat.set(ChatCopyOption.PET_HIGHLIGHT_COLOR, 0x4080C0);
        profile.chat.set(ChatCopyOption.PET_HIGHLIGHT_ALPHA, 0x7E);
        String current = profile.preset.copyCode();
        String legacy = new String(Base64.getUrlDecoder().decode(current.substring("VELLUM1:".length())),
                StandardCharsets.UTF_8).replace("chat.PET_HIGHLIGHT_ALPHA=126\n", "");
        profile.preset.readCode("VELLUM1:" +
                Base64.getUrlEncoder().encodeToString(legacy.getBytes(StandardCharsets.UTF_8))).run();
        assertEquals(0x4080C0, profile.chat.get(ChatCopyOption.PET_HIGHLIGHT_COLOR));
        assertEquals(0xFF, profile.chat.get(ChatCopyOption.PET_HIGHLIGHT_ALPHA));
        profile.preset.readCode(current).run();
        assertEquals(0x7E, profile.chat.get(ChatCopyOption.PET_HIGHLIGHT_ALPHA));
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
        assertEquals(0, profile.chat.get(ChatCopyOption.TABS));
        assertFalse(profile.favorites.hasFavorites());
    }

    @Test
    void loadsPresetFromKillTimerBuild(@TempDir Path directory) throws IOException {
        String favorite = "screen.vellum.chat.slayer_kill_time";
        Files.writeString(directory.resolve("favorites.txt"), favorite + "\n");
        var profile = new Profile(directory);
        String code = profile.preset.copyCode();
        String payload = new String(Base64.getUrlDecoder().decode(code.substring("VELLUM1:".length())),
                StandardCharsets.UTF_8);
        String legacy = payload + "chat.SLAYER_KILL_TIME=1\nfavorite=chat.slayer_kill_time\n";
        profile.scales.set(ModelScales.Target.SELF, 135);
        profile.preset.readCode("VELLUM1:" +
                Base64.getUrlEncoder().encodeToString(legacy.getBytes(StandardCharsets.UTF_8))).run();
        assertEquals(100, profile.scales.get(ModelScales.Target.SELF));
        assertFalse(profile.favorites.hasFavorites());
        assertEquals(code, profile.preset.copyCode());
    }

    @Test
    void olderPresetsKeepPositionalMessagesWithoutTheRoute(@TempDir Path directory) throws IOException {
        Files.writeString(directory.resolve("favorites.txt"), SettingFavorites.REMOVED_POSITION_ROUTE_FAVORITE + "\n");
        var profile = new Profile(directory);
        assertFalse(profile.favorites.hasFavorites());
        String code = profile.preset.copyCode();
        String payload = new String(Base64.getUrlDecoder().decode(code.substring("VELLUM1:".length())),
                StandardCharsets.UTF_8);
        assertFalse(payload.contains("chat.POSITIONAL_MESSAGE_ROUTE"));
        String legacy = payload.replace("chat.POSITIONAL_MESSAGES=0", "chat.POSITIONAL_MESSAGES=1")
                + "chat.POSITIONAL_MESSAGE_ROUTE=1\nfavorite=settings.dungeons.positional_message_route\n";
        profile.preset.readCode("VELLUM1:" +
                Base64.getUrlEncoder().encodeToString(legacy.getBytes(StandardCharsets.UTF_8))).run();
        assertEquals(1, profile.chat.get(ChatCopyOption.POSITIONAL_MESSAGES));
        assertFalse(profile.favorites.hasFavorites());
    }

    @Test
    void loadsSettingsPreviewPresetWithoutRetiredSlayerItemOptions(@TempDir Path directory) throws IOException {
        Files.writeString(directory.resolve("favorites.txt"),
                "screen.vellum.settings.slayer.slayer_ground_item_size\n");
        var profile = new Profile(directory);
        assertFalse(profile.favorites.hasFavorites());
        profile.scales.set(ModelScales.Target.SELF, 135);
        String code = profile.preset.copyCode();
        String payload = new String(Base64.getUrlDecoder().decode(code.substring("VELLUM1:".length())),
                StandardCharsets.UTF_8);
        String legacy = payload + "chat.SLAYER_GROUND_ITEM_SIZE=425\nchat.SLAYER_GROUND_ITEM_TIMEOUT=5\n"
                + "favorite=settings.slayer.slayer_ground_item_size\nfavorite=settings.slayer.slayer_ground_item_timeout\n";
        profile.scales.set(ModelScales.Target.SELF, 100);
        profile.preset.readCode("VELLUM1:" +
                Base64.getUrlEncoder().encodeToString(legacy.getBytes(StandardCharsets.UTF_8))).run();
        assertEquals(135, profile.scales.get(ModelScales.Target.SELF));
        assertFalse(profile.favorites.hasFavorites());
        assertEquals(code, profile.preset.copyCode());
    }

    @Test
    void legacyCombinedSettingsCarryOverAndExplicitNewValuesWin(@TempDir Path directory) throws IOException {
        Files.writeString(directory.resolve("chat.properties"),
                "slot_locking=1\nmissing_enchants=1\nslot_binding=0\nparty_fiesta=0\nparty_glossy=1\n");
        var profile = new Profile(directory);
        assertEquals(0, profile.chat.get(ChatCopyOption.SLOT_BINDING));
        assertEquals(1, profile.chat.get(ChatCopyOption.ENCHANTMENT_UPGRADES));
        assertEquals(1, profile.chat.get(ChatCopyOption.PARTY_GLOSSY));
        assertEquals(0, profile.chat.get(ChatCopyOption.PARTY_MINERALS));

        String code = profile.preset.copyCode();
        String payload = new String(Base64.getUrlDecoder().decode(code.substring("VELLUM1:".length())),
                StandardCharsets.UTF_8).replace("chat.SLOT_BINDING=0\n", "")
                .replace("chat.ENCHANTMENT_UPGRADES=1\n", "")
                .replace("chat.PARTY_GLOSSY=1\n", "").replace("chat.PARTY_MINERALS=0\n", "");
        profile.chat.set(ChatCopyOption.ENCHANTMENT_UPGRADES, 0);
        profile.preset.readCode("VELLUM1:" +
                Base64.getUrlEncoder().encodeToString(payload.getBytes(StandardCharsets.UTF_8))).run();
        assertEquals(1, profile.chat.get(ChatCopyOption.SLOT_BINDING));
        assertEquals(1, profile.chat.get(ChatCopyOption.ENCHANTMENT_UPGRADES));
        assertEquals(0, profile.chat.get(ChatCopyOption.PARTY_GLOSSY));
        assertEquals(0, profile.chat.get(ChatCopyOption.PARTY_MINERALS));

        profile.preset.readCode(code).run();
        assertEquals(0, profile.chat.get(ChatCopyOption.SLOT_BINDING));
        assertEquals(1, profile.chat.get(ChatCopyOption.PARTY_GLOSSY));
    }

    @Test
    void oldPartyFavoritesMoveToTheMatchingDropdowns(@TempDir Path directory) throws IOException {
        String prefix = "screen.vellum.settings.party_commands.";
        Files.writeString(directory.resolve("favorites.txt"), prefix + "party_level\n" + prefix + "party_fiesta\n");
        var profile = new Profile(directory);
        assertEquals(java.util.Set.of(prefix + "profile", prefix + "mining_fiesta"), profile.favorites.snapshot());

        String payload = new String(Base64.getUrlDecoder().decode(
                SettingsPreset.BUILT_IN_CODE.substring("VELLUM1:".length())), StandardCharsets.UTF_8);
        payload += "favorite=settings.party_commands.party_help\n";
        profile.preset.readCode("VELLUM1:" +
                Base64.getUrlEncoder().encodeToString(payload.getBytes(StandardCharsets.UTF_8))).run();
        assertEquals(java.util.Set.of("screen.vellum.held_item.size_and_position.scale",
                "screen.vellum.held_item.size_and_position.x", "screen.vellum.held_item.size_and_position.y",
                "screen.vellum.held_item.swing", prefix + "general"), profile.favorites.snapshot());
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
            chat = new IntegerSettings<>(directory.resolve("chat.properties"),
                    ChatCopyOption.class, ChatCopyOption.previousOptions());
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
