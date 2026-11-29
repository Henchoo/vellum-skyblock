package dev.skyblockcompanion.chat;

import dev.skyblockcompanion.chatcopy.ChatClipboardText;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.slf4j.LoggerFactory;

public final class ChatTools {
    public static final int HISTORY_LIMIT = 16384;
    public static final int DUPLICATE_WINDOW = 10;
    public static String lastQuery = "";
    private static String filter = "";
    private static String nameFormat = "<$>";
    private static int nameColor = 0xffffff;

    private ChatTools() {}

    public static void loadSettings() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("vellum-chat.properties");
        Properties settings = new Properties();
        try {
            if (Files.exists(file)) {
                try (var reader = Files.newBufferedReader(file)) { settings.load(reader); }
                nameFormat = settings.getProperty("playerNameFormat", "<$>");
                nameColor = Integer.decode(settings.getProperty("playerNameColor", "#FFFFFF"));
            } else {
                settings.setProperty("playerNameFormat", nameFormat);
                settings.setProperty("playerNameColor", "#FFFFFF");
                try (var writer = Files.newBufferedWriter(file)) { settings.store(writer, "$ stands for the player name"); }
            }
        } catch (IOException | IllegalArgumentException e) {
            LoggerFactory.getLogger("vellum").warn("Could not load chat settings", e);
        }
    }

    public static void setFilter(String query) { filter = query.toLowerCase(Locale.ROOT); }

    public static boolean matches(Component message) {
        return filter.isEmpty() || ChatClipboardText.fromMessage(message).toLowerCase(Locale.ROOT).contains(filter);
    }

    public static Component playerFormat(Component message) {
        if (!(message.getContents() instanceof TranslatableContents text)
                || !text.getKey().equals("chat.type.text") || text.getArgs().length != 2) return message;
        Object[] args = text.getArgs();
        var result = Component.empty().setStyle(message.getStyle());
        var name = Component.empty().withColor(nameColor);
        String[] pieces = nameFormat.split("\\$", -1);
        for (int i = 0; i < pieces.length; i++) {
            if (i > 0) name.append(asComponent(args[0]));
            name.append(pieces[i]);
        }
        result.append(name).append(" ").append(asComponent(args[1]));
        message.getSiblings().forEach(result::append);
        return result;
    }

    private static Component asComponent(Object value) {
        return value instanceof Component component ? component : Component.literal(String.valueOf(value));
    }

    public static Component separator(String label) {
        return Component.translatableWithFallback("vellum.chat.boundary", "[%s]", label).withStyle(ChatFormatting.AQUA);
    }

    public static boolean isSeparator(Component message) {
        return message.getContents() instanceof TranslatableContents text && text.getKey().equals("vellum.chat.boundary");
    }
}
