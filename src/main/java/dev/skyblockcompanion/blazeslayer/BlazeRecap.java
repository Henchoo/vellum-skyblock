package dev.skyblockcompanion.blazeslayer;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.regex.Pattern;

public final class BlazeRecap {
    private static final long BREAK_MILLIS = 120_000;
    private static final List<String> TIERS = List.of("I", "II", "III", "IV");
    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-or]");
    private static final Pattern BLAZE_SPAWN = Pattern.compile(
            "SLAYER BOSS! The Inferno Demonlord (IV|III|II|I) spawned!");
    private final Properties totals = new Properties();
    private final long[] sessionKills = new long[TIERS.size()];
    private final Path file;
    private int tier = -1;
    private Long questStart;
    private Long idleSince;
    private Long fightStart;
    private Long lastKill;
    private long gapTotal;
    private long gaps;
    private long sessionFightTotal;
    private long sessionFights;
    private boolean dirty;

    public BlazeRecap(Path file) {
        this.file = file;
    }

    public void load() throws IOException {
        if (Files.notExists(file)) return;
        var saved = new Properties();
        try (var reader = Files.newBufferedReader(file)) {
            saved.load(reader);
        }
        totals.putAll(saved);
    }

    public boolean observeChat(String message, long now) {
        String line = FORMATTING.matcher(message).replaceAll("").strip();
        if (line.startsWith("SLAYER BOSS! The ") && line.endsWith(" spawned!")) {
            var spawn = BLAZE_SPAWN.matcher(line);
            if (spawn.matches()) {
                if (fightStart == null) {
                    if (idleSince != null && (questStart == null ? now : questStart) - idleSince >= BREAK_MILLIS) {
                        breakChain();
                    }
                    idleSince = null;
                    tier = TIERS.indexOf(spawn.group(1));
                    fightStart = now;
                }
            } else {
                resetQuest();
                breakChain();
            }
            return false;
        }
        return switch (line) {
            case "SLAYER QUEST STARTED!" -> {
                resetQuest();
                questStart = now;
                yield false;
            }
            case "SLAYER QUEST FAILED!" -> {
                resetQuest();
                if (lastKill != null && idleSince == null) idleSince = now;
                yield false;
            }
            case "SLAYER QUEST COMPLETE!" -> {
                if (fightStart == null) yield false;
                sessionKills[tier]++;
                add("tier-" + TIERS.get(tier), 1);
                if (lastKill != null) {
                    gapTotal += now - lastKill;
                    gaps++;
                }
                lastKill = now;
                long duration = Math.max(1, now - fightStart);
                sessionFightTotal += duration;
                sessionFights++;
                add("fight-total", duration);
                add("fights", 1);
                if (read("fastest") == 0 || duration < read("fastest")) {
                    totals.setProperty("fastest", Long.toString(duration));
                }
                resetQuest();
                idleSince = now;
                dirty = true;
                yield true;
            }
            default -> false;
        };
    }

    public void resetQuest() {
        tier = -1;
        questStart = null;
        fightStart = null;
    }

    private void breakChain() {
        lastKill = null;
        idleSince = null;
    }

    public void resetSession() {
        resetQuest();
        Arrays.fill(sessionKills, 0);
        breakChain();
        gapTotal = gaps = sessionFightTotal = sessionFights = 0;
    }

    public List<String> summary() {
        var lines = new ArrayList<String>();
        lines.add("Fastest fight " + average(read("fastest"), read("fights") > 0 ? 1 : 0)
                + "  •  All-time avg " + average(read("fight-total"), read("fights")));
        lines.add("Session avg fight " + average(sessionFightTotal, sessionFights)
                + "  •  Avg kill interval " + average(gapTotal, gaps));
        var kills = new ArrayList<String>();
        for (int index = 0; index < TIERS.size(); index++) {
            String tierName = TIERS.get(index);
            kills.add(tierName + " " + sessionKills[index] + "/" + read("tier-" + tierName));
        }
        lines.add("Kills (session/all time)  •  " + String.join("   ", kills));
        return lines;
    }

    private static String average(long sum, long count) {
        if (count == 0) return "—";
        long tenths = Math.round((double) sum / count / 100);
        if (tenths < 600) return String.format(Locale.ROOT, "%d.%ds", tenths / 10, tenths % 10);
        return String.format(Locale.ROOT, "%dm %02d.%ds", tenths / 600, tenths / 10 % 60, tenths % 10);
    }

    private long read(String key) {
        try {
            return Math.max(0, Long.parseLong(totals.getProperty(key, "0")));
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private void add(String key, long amount) {
        totals.setProperty(key, Long.toString(read(key) + amount));
    }

    public void save() throws IOException {
        if (!dirty) return;
        Path directory = file.toAbsolutePath().getParent();
        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, "vellum-blaze-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(temporary)) {
                totals.store(writer, "Vellum Blaze Slayer recap");
            }
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
