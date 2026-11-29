package dev.skyblockcompanion.settings;

import dev.skyblockcompanion.chatcopy.ChatCopyOption;
import dev.skyblockcompanion.helditem.HeldItemOption;
import dev.skyblockcompanion.modelscale.ModelScales;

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
    private static final String PREFIX = "VELLUM1:";
    private static final String FAVORITE_PREFIX = "screen.skyblock_companion.";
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
        for (String entry : data.split("\n")) {
            int separator = entry.indexOf('=');
            if (separator < 0) {
                throw new IllegalArgumentException("Invalid preset entry");
            }
            String key = entry.substring(0, separator);
            String value = entry.substring(separator + 1);
            if (key.equals("favorite") && value.matches("[a-z0-9_.]+")) {
                favoriteKeys.add(FAVORITE_PREFIX + value);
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
        }
        if (seen.size() != settings.size()) {
            throw new IllegalArgumentException("Preset settings do not match this Vellum version");
        }
        return () -> {
            changes.forEach(Runnable::run);
            favorites.replace(favoriteKeys);
        };
    }
}
