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
    private static final long COMPLETION_CONFIRMATION_MILLIS = 5_000;
    private static final List<String> TIERS = List.of("I", "II", "III", "IV");
    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-or]");
    private static final Pattern BLAZE_SPAWN = Pattern.compile(
            "SLAYER BOSS! The Inferno Demonlord (IV|III|II|I) spawned!");
    private static final Pattern BLAZE_XP = Pattern.compile(
            "Blaze Slayer LVL [0-9]+ - (?:Next LVL in [0-9,]+ XP!|MAX LEVEL!)");
    private final Properties totals = new Properties();
    private final long[] sessionKills = new long[TIERS.size()];
    private final Path file;
    private int tier = -1;
    private Long questStart;
    private Long idleSince;
    private Long fightStart;
    private Long cocoonTime;
    private Long pendingCompletion;
    private long sessionUnknownTier;
    private Long lastKill;
    private long gapTotal;
    private long gaps;
    private final List<Long> spawnTimes = new ArrayList<>();
    private final List<Long> fightTimes = new ArrayList<>();
    private final List<Long> lifetimeSpawnTimes = new ArrayList<>();
    private final List<Long> lifetimeFightTimes = new ArrayList<>();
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
        loadSamples("spawn-samples", lifetimeSpawnTimes);
        loadSamples("fight-samples", lifetimeFightTimes);
    }

    private void loadSamples(String key, List<Long> samples) {
        samples.clear();
        var recorded = new java.util.StringTokenizer(totals.getProperty(key, ""), ",");
        while (recorded.hasMoreTokens()) {
            try {
                long duration = Long.parseLong(recorded.nextToken());
                if (duration >= 0) samples.add(duration);
            } catch (NumberFormatException ignored) {
                // Keep the remaining samples if one entry is damaged.
            }
        }
    }

    private static String encodeSamples(List<Long> samples) {
        var encoded = new java.util.StringJoiner(",");
        for (long duration : samples) encoded.add(Long.toString(duration));
        return encoded.toString();
    }

    public boolean observeChat(String message, long now) {
        String line = FORMATTING.matcher(message).replaceAll("").strip();
        if (pendingCompletion != null && now - pendingCompletion > COMPLETION_CONFIRMATION_MILLIS) {
            pendingCompletion = null;
        }
        if (pendingCompletion != null && BLAZE_XP.matcher(line).matches()) {
            recordKill(pendingCompletion);
            return true;
        }
        if (line.startsWith("SLAYER BOSS! The ") && line.endsWith(" spawned!")) {
            pendingCompletion = null;
            var spawn = BLAZE_SPAWN.matcher(line);
            if (spawn.matches()) {
                if (fightStart == null) {
                    tier = TIERS.indexOf(spawn.group(1));
                    fightStart = now;
                    if (questStart != null) {
                        long duration = now - questStart;
                        spawnTimes.add(duration);
                        lifetimeSpawnTimes.add(duration);
                        add("spawn-total", duration);
                        add("spawns", 1);
                        dirty = true;
                        return true;
                    }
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
                if (lastKill != null && (questStart != null || fightStart != null)) idleSince = now;
                resetQuest();
                yield false;
            }
            case "SLAYER QUEST COMPLETE!" -> {
                if (fightStart == null) {
                    if (questStart != null && pendingCompletion == null) pendingCompletion = now;
                    yield false;
                }
                recordKill(now);
                yield true;
            }
            case "YOU COCOONED YOUR SLAYER BOSS" -> {
                if (fightStart != null && cocoonTime == null) cocoonTime = now;
                yield false;
            }
            default -> false;
        };
    }

    private void recordKill(long now) {
        long activityStart = questStart != null ? questStart : fightStart != null ? fightStart : now;
        if (idleSince != null && activityStart - idleSince >= BREAK_MILLIS) breakChain();
        if (tier < 0) {
            sessionUnknownTier++;
            add("tier-unknown", 1);
        } else {
            sessionKills[tier]++;
            add("tier-" + TIERS.get(tier), 1);
        }
        if (lastKill != null) {
            gapTotal += now - lastKill;
            gaps++;
        }
        lastKill = now;
        if (fightStart != null) {
            long duration = Math.max(1, (cocoonTime == null ? now : cocoonTime) - fightStart);
            fightTimes.add(duration);
            lifetimeFightTimes.add(duration);
            add("fight-total", duration);
            add("fights", 1);
            if (read("fastest") == 0 || duration < read("fastest")) {
                totals.setProperty("fastest", Long.toString(duration));
            }
        }
        resetQuest();
        idleSince = now;
        dirty = true;
    }

    public void resetQuest() {
        tier = -1;
        questStart = null;
        fightStart = null;
        cocoonTime = null;
        pendingCompletion = null;
    }

    private void breakChain() {
        lastKill = null;
        idleSince = null;
    }

    public void resetSession() {
        resetQuest();
        Arrays.fill(sessionKills, 0);
        sessionUnknownTier = 0;
        breakChain();
        gapTotal = gaps = 0;
        spawnTimes.clear();
        fightTimes.clear();
    }

    public List<String> summary() {
        long kills = Arrays.stream(sessionKills).sum() + sessionUnknownTier;
        String pace = gapTotal > 0 ? String.format(Locale.ROOT, "%.1f", gaps * 3_600_000.0 / gapTotal) : "—";
        return List.of("Session kills " + kills + "  •  Bosses/hour " + pace,
                "Session median spawn " + median(spawnTimes) + "  •  Median kill " + median(fightTimes),
                "All-time median spawn " + median(lifetimeSpawnTimes) + "  •  Median kill " + median(lifetimeFightTimes));
    }

    private static String median(List<Long> samples) {
        if (samples.isEmpty()) return "—";
        var sorted = new ArrayList<>(samples);
        sorted.sort(null);
        int middle = sorted.size() / 2;
        if (sorted.size() % 2 == 1) return average(sorted.get(middle), 1);
        return average(sorted.get(middle - 1) + sorted.get(middle), 2);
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
        totals.setProperty("spawn-samples", encodeSamples(lifetimeSpawnTimes));
        totals.setProperty("fight-samples", encodeSamples(lifetimeFightTimes));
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
