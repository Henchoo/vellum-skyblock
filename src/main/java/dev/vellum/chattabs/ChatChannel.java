package dev.vellum.chattabs;

import java.util.Locale;
import java.util.regex.Pattern;

public enum ChatChannel {
    ALL("All", ""),
    PARTY("Party", "/pchat "),
    GUILD("Guild", "/g chat "),
    PRIVATE("Private", "/msg ");

    private static final String PLAYER = "[A-Za-z0-9_]{1,16}";
    private static final Pattern USERNAME = Pattern.compile(PLAYER);
    private static final String SENDER_DECORATION = "(?:\\[[^\\]\\r\\n]+]|[\\p{S}\\p{Co}\\p{M}\\p{Cf}]+) +";
    private static final Pattern MESSAGE_HEADER = Pattern.compile(
            "(Party > |Guild > |From |To )(?:" + SENDER_DECORATION + ")*(" + PLAYER + ")"
                    + "(?: +\\[[^\\]\\r\\n]+])*: ");
    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-or]");

    private static final Pattern SKYBLOCK_TITLE = Pattern.compile("(?i)[^\\p{L}\\p{N}]*SKYBLOCK[^\\p{L}\\p{N}]*");

    private final String label;
    private final String command;

    ChatChannel(String label, String command) {
        this.label = label;
        this.command = command;
    }

    public String label() {
        return label;
    }

    public boolean includes(String message) {
        return this == ALL || this == destination(message);
    }

    public static ChatChannel destination(String message) {
        var header = MESSAGE_HEADER.matcher(plain(message));
        if (!header.lookingAt()) return ALL;
        return switch (header.group(1)) {
            case "Party > " -> PARTY;
            case "Guild > " -> GUILD;
            default -> PRIVATE;
        };
    }

    public String prefix(String recipient) {
        return this == PRIVATE ? command + recipient + " " : command;
    }

    public static String partyMessage(String message) {
        String plainMessage = plain(message);
        var header = MESSAGE_HEADER.matcher(plainMessage);
        if (!header.lookingAt() || !header.group(1).equals("Party > ")) return "";
        return plainMessage.substring(header.end());
    }

    public static String partySender(String message) {
        var header = MESSAGE_HEADER.matcher(plain(message));
        return header.lookingAt() && header.group(1).equals("Party > ") ? header.group(2) : "";
    }

    public static boolean isUsername(String text) {
        return USERNAME.matcher(text).matches();
    }

    public static boolean isSkyBlock(String host, String sidebar) {
        return isHypixel(host) && SKYBLOCK_TITLE.matcher(plain(sidebar)).matches();
    }

    public static boolean isHypixel(String host) {
        String domain = host.toLowerCase(Locale.ROOT);
        if (domain.endsWith(".")) domain = domain.substring(0, domain.length() - 1);
        return domain.equals("hypixel.net") || domain.endsWith(".hypixel.net");
    }

    private static String plain(String text) {
        return FORMATTING.matcher(text).replaceAll("");
    }
}
