package dev.vellum.settings;

import dev.vellum.chatcopy.ChatCopyOption;
import dev.vellum.helditem.HeldItemOption;
import dev.vellum.modelscale.ModelScales;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.ObjIntConsumer;
import java.util.function.ToIntFunction;

final class SettingsPreset {
    static final String BUILT_IN_CODE =
            "VELLUM1:c2NhbGUuU0VMRj02MQpzY2FsZS5QTEFZRVJTPTEwMApzY2FsZS5OUENTPTEwMAppdGVtLlJPTEw9MAppdGVtLllBVz0yNQppdGVtLlBJ"
            + "VENIPTAKaXRlbS5TQ0FMRT0yMAppdGVtLlg9MzAKaXRlbS5ZPTE5Cml0ZW0uWj0tNTAKaXRlbS5TV0lOR19TUEVFRD0xOQppdGVtLklHTk9SRV9I"
            + "QVNURT0xCmNoYXQuQ1RSTF9DTElDS19DT1BZPTEKY2hhdC5DTE9DS19USU1FPTAKY2hhdC5TRUFSQ0g9MQpjaGF0LlBMQVlFUl9TSVpJTkc9MQpj"
            + "aGF0LklURU1fUk9UQVRJT049MQpjaGF0LklURU1fVFJBTlNGT1JNPTEKY2hhdC5JVEVNX1NXSU5HPTEKY2hhdC5DSEFUPTEKY2hhdC5DT01QQUNU"
            + "X0RVUExJQ0FURVM9MQpjaGF0LkRVUExJQ0FURV9ESVNUQU5DRT0zNQpjaGF0LlRBQlM9MQpmYXZvcml0ZT1oZWxkX2l0ZW0uc2l6ZV9hbmRfcG9z"
            + "aXRpb24uc2NhbGUKZmF2b3JpdGU9aGVsZF9pdGVtLnNpemVfYW5kX3Bvc2l0aW9uLngKZmF2b3JpdGU9aGVsZF9pdGVtLnNpemVfYW5kX3Bvc2l0"
            + "aW9uLnkKZmF2b3JpdGU9aGVsZF9pdGVtLnN3aW5nCg";

    private static final String PREFIX = "VELLUM1:";
    private static final String FAVORITE_PREFIX = "screen.vellum.";
    private static final String LEGACY_DYNAMIC_CHAT = "chat.DYNAMIC_POSITION";
    private static final String LEGACY_SLAYER_KILL_TIME = "chat.SLAYER_KILL_TIME";
    private static final String LEGACY_POSITION_ROUTE = "chat.POSITIONAL_MESSAGE_ROUTE";
    private static final String LEGACY_SLAYER_ITEM_SIZE = "chat.SLAYER_GROUND_ITEM_SIZE";
    private static final String LEGACY_SLAYER_ITEM_TIMEOUT = "chat.SLAYER_GROUND_ITEM_TIMEOUT";
    private static final String CHAT_TABS = "chat.TABS";
    private static final int MAX_LENGTH = 8192;

    private record Setting(IntegerSettings.Option option, IntSupplier read, IntConsumer write) {}

    private final Map<String, Setting> settings = new LinkedHashMap<>();
    private final SettingFavorites favorites;

    SettingsPreset(ModelScales scales, IntegerSettings<HeldItemOption> heldItems,
                   IntegerSettings<ChatCopyOption> chat, SettingFavorites favorites) {
        register("scale", ModelScales.Target.values(), scales::get, scales::set);
        register("item", HeldItemOption.values(), heldItems::get, heldItems::set);
        register("chat", ChatCopyOption.values(), chat::get, chat::set);
        this.favorites = favorites;
    }

    private <T extends Enum<T> & IntegerSettings.Option> void register(
            String group, T[] options, ToIntFunction<T> read, ObjIntConsumer<T> write) {
        for (T option : options) {
            settings.put(group + "." + option.name(),
                    new Setting(option, () -> read.applyAsInt(option), value -> write.accept(option, value)));
        }
    }

    String copyCode() {
        var data = new StringBuilder();
        settings.forEach((key, setting) -> data.append(key).append('=').append(setting.read().getAsInt()).append('\n'));
        for (String key : favorites.snapshot()) {
            if (key.startsWith(FAVORITE_PREFIX)) {
                data.append("favorite=").append(key.substring(FAVORITE_PREFIX.length())).append('\n');
            }
        }
        return PREFIX + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(data.toString().getBytes(StandardCharsets.UTF_8));
    }

    Runnable readCode(String clipboard) {
        String code = clipboard.strip();
        if (!code.startsWith(PREFIX) || code.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("Invalid preset code");
        }
        String data = new String(Base64.getUrlDecoder().decode(code.substring(PREFIX.length())),
                StandardCharsets.UTF_8);
        if (!data.endsWith("\n")) {
            throw new IllegalArgumentException("Incomplete preset");
        }
        Set<String> favoriteKeys = new TreeSet<>();
        Set<String> seen = new TreeSet<>();
        List<Runnable> changes = new ArrayList<>();
        Map<String, Integer> imported = new LinkedHashMap<>();
        for (String entry : data.split("\n")) {
            int separator = entry.indexOf('=');
            if (separator < 0) {
                throw new IllegalArgumentException("Invalid preset entry");
            }
            String key = entry.substring(0, separator);
            String value = entry.substring(separator + 1);
            if (key.equals("favorite") && value.matches("[a-z0-9_.]+")) {
                String favorite = FAVORITE_PREFIX + value;
                if (!SettingFavorites.isRemoved(favorite)) {
                    favoriteKeys.add(favorite);
                }
                continue;
            }
            if ((key.equals(LEGACY_DYNAMIC_CHAT) || key.equals(LEGACY_SLAYER_KILL_TIME) || key.equals(LEGACY_POSITION_ROUTE))
                    && (value.equals("0") || value.equals("1")) && seen.add(key)) {
                continue;
            }
            if (key.equals(LEGACY_SLAYER_ITEM_SIZE) || key.equals(LEGACY_SLAYER_ITEM_TIMEOUT)) {
                int number = Integer.parseInt(value);
                boolean valid = key.equals(LEGACY_SLAYER_ITEM_SIZE) ? number >= 100 && number <= 500 : number >= 1 && number <= 30;
                if (!valid || !seen.add(key)) {
                    throw new IllegalArgumentException("Invalid legacy Slayer setting");
                }
                continue;
            }
            Setting setting = settings.get(key);
            if (setting == null || !seen.add(key)) {
                throw new IllegalArgumentException("Unknown or duplicate preset setting");
            }
            int number = Integer.parseInt(value);
            if (number < setting.option().min() || number > setting.option().max()) {
                throw new IllegalArgumentException("Preset value out of range");
            }
            changes.add(() -> setting.write().accept(number));
            imported.put(key, number);
        }
        if (seen.remove(LEGACY_DYNAMIC_CHAT) && seen.add(CHAT_TABS)) {
            changes.add(() -> settings.get(CHAT_TABS).write().accept(ChatCopyOption.TABS.defaultValue()));
        }
        seen.remove(LEGACY_SLAYER_KILL_TIME);
        seen.remove(LEGACY_POSITION_ROUTE);
        seen.remove(LEGACY_SLAYER_ITEM_SIZE);
        seen.remove(LEGACY_SLAYER_ITEM_TIMEOUT);
        // Older presets predate the Dungeons section. Preserve the current dungeon choices.
        var dungeonKeys = List.of("chat.DUNGEONS", "chat.GLOWING_DRAGONS", "chat.DRAGON_AIM_WAYPOINTS",
                "chat.ARROW_STACK_WAYPOINTS");
        if (dungeonKeys.stream().noneMatch(seen::contains)) seen.addAll(dungeonKeys);
        seen.add("chat.ALWAYS_NIGHT");
        seen.add("chat.COPY_SINGLE_LINE");
        seen.addAll(List.of("chat.SLOT_LOCKING", "chat.MISSING_ENCHANTS", "chat.ENCHANTS_REQUIRE_SHIFT"));
        seen.addAll(List.of("chat.CHAT_ARCHIVE", "chat.ACTIVE_PET_HIGHLIGHT", "chat.PARTY_COMMANDS"));
        seen.add("chat.PET_HIGHLIGHT_COLOR");
        if (imported.containsKey("chat.PET_HIGHLIGHT_COLOR") && !seen.contains("chat.PET_HIGHLIGHT_ALPHA")) {
            changes.add(() -> settings.get("chat.PET_HIGHLIGHT_ALPHA").write().accept(ChatCopyOption.PET_HIGHLIGHT_ALPHA.defaultValue()));
        }
        seen.add("chat.PET_HIGHLIGHT_ALPHA");
        seen.add("chat.POSITIONAL_MESSAGES");
        ChatCopyOption.previousOptions().forEach((option, previous) -> {
            String key = "chat." + option.name();
            Integer previousValue = imported.get("chat." + previous.name());
            if (seen.add(key) && previousValue != null) {
                changes.add(() -> settings.get(key).write().accept(previousValue));
            }
        });
        ChatCopyOption.PARTY_REPLIES.forEach(option -> seen.add("chat." + option.name()));
        if (seen.size() != settings.size()) {
            throw new IllegalArgumentException("Preset settings do not match this Vellum version");
        }
        return () -> {
            changes.forEach(Runnable::run);
            favorites.replace(favoriteKeys);
        };
    }
}
