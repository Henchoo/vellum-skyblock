package dev.vellum.slayer;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.regex.Pattern;

public final class SlayerRecap {
    private static final long BREAK_MILLIS = 120_000;
    static final long COMPLETION_CONFIRMATION_MILLIS = 5_000;
    private static final List<String> TIERS = List.of("I", "II", "III", "IV", "V");
    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-or]");
    public enum Type {
        ZOMBIE("Zombie", "Revenant Horror"),
        SPIDER("Spider", "Tarantula Broodfather"),
        WOLF("Wolf", "Sven Packmaster"),
        ENDERMAN("Enderman", "Voidgloom Seraph"),
        BLAZE("Blaze", "Inferno Demonlord"),
        VAMPIRE("Vampire", "Riftstalker Bloodfiend");

        public final String label;
        final String bossName;
        private final Pattern spawn;
        private final Pattern xp;

        Type(String label, String boss) {
            this.label = label;
            bossName = boss;
            spawn = Pattern.compile("SLAYER BOSS! The (?:☠ )?" + boss + " (IV|III|II|I|V) spawned!");
            xp = Pattern.compile(label + " Slayer LVL [0-9]+ - (?:Next LVL in [0-9,]+ XP!|MAX LEVEL!|LVL MAXED OUT!)");
        }

        public String command() {
            return label.toLowerCase(Locale.ROOT);
        }

        boolean matchesXp(String line) {
            return xp.matcher(line).matches();
        }

        int spawnTier(String line) {
            if (this == WOLF && line.equals("SLAYER BOSS! The ☠ Packmaster Soul spawned!")) {
                return TIERS.indexOf("V");
            }
            var match = spawn.matcher(line);
            return match.matches() ? TIERS.indexOf(match.group(1)) : -1;
        }
    }

    private final Type type;
    private final Properties totals = new Properties();
    private long sessionKills;
    private final Path file;
    private int tier = -1;
    private Long questStart;
    private Long idleSince;
    private Long fightStart;
    private Long cocoonTime;
    private Long pendingCompletion;
    private int highestTier = -1;
    private Long lastKill;
    private long gapTotal;
    private long gaps;
    private long spawnTotal;
    private long spawns;
    private long fightTotal;
    private long fights;
    private boolean dirty;

    public SlayerRecap(Type type, Path file) {
        this.type = type;
        this.file = file;
    }

    public void load() throws IOException {
        if (Files.notExists(file)) return;
        var saved = new Properties();
        try (var reader = Files.newBufferedReader(file)) {
            saved.load(reader);
        }
        totals.putAll(saved);
        for (int index = 0; index < TIERS.size(); index++) {
            if (read("tier-" + TIERS.get(index)) > 0) highestTier = index;
        }
        finishSessionRecords();
    }

    public long trackedKills() {
        return TIERS.stream().mapToLong(tier -> read("tier-" + tier)).sum();
    }

    public long trackedTierFiveKills() {
        return read("tier-V");
    }

    long trackedKillsAtTier(int tier) {
        return read("tier-" + TIERS.get(tier - 1));
    }

    public int onlyTrackedTier() {
        long total = trackedKills();
        if (total == 0) return 0;
        for (int index = 0; index < TIERS.size(); index++) {
            if (read("tier-" + TIERS.get(index)) == total) return index + 1;
        }
        return 0;
    }

    public boolean observeChat(String message, long now) {
        String line = FORMATTING.matcher(message).replaceAll("").strip();
        if (pendingCompletion != null && now - pendingCompletion > COMPLETION_CONFIRMATION_MILLIS) {
            pendingCompletion = null;
        }
        if (pendingCompletion != null && type.matchesXp(line)) {
            resetQuest();
            breakChain();
            return false;
        }
        if (line.startsWith("SLAYER BOSS! The ") && line.endsWith(" spawned!")) {
            pendingCompletion = null;
            int spawnedTier = type.spawnTier(line);
            if (spawnedTier >= 0) {
                if (fightStart == null) {
                    tier = spawnedTier;
                    fightStart = now;
                    if (tier != highestTier) breakChain();
                    if (tier == highestTier && questStart != null) {
                        recordSpawn(now - questStart);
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
                if (tier < highestTier) {
                    resetQuest();
                    yield false;
                }
                if (tier > highestTier) {
                    clearSessionStats();
                    highestTier = tier;
                    if (questStart != null) recordSpawn(fightStart - questStart);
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

    public String tierLabel() {
        return highestTier < 0 ? "" : " " + TIERS.get(highestTier);
    }

    private void recordSpawn(long duration) {
        spawnTotal += duration;
        spawns++;
        add("spawn-total", duration);
        add("spawns", 1);
        dirty = true;
    }

    private void recordKill(long now) {
        long activityStart = questStart != null ? questStart : fightStart != null ? fightStart : now;
        if (idleSince != null && activityStart - idleSince >= BREAK_MILLIS) breakChain();
        sessionKills++;
        add("tier-" + TIERS.get(tier), 1);
        if (lastKill != null) {
            gapTotal += now - lastKill;
            gaps++;
            add("gap-total", now - lastKill);
            add("gaps", 1);
        }
        lastKill = now;
        if (fightStart != null) {
            long duration = Math.max(1, (cocoonTime == null ? now : cocoonTime) - fightStart);
            fightTotal += duration;
            fights++;
            add("fight-total", duration);
            add("fights", 1);
            if (read("fastest") == 0 || duration < read("fastest")) {
                totals.setProperty(storageKey("fastest"), Long.toString(duration));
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
        snapshotSession();
        finishSessionRecords();
        clearSessionStats();
    }

    private void clearSessionStats() {
        sessionKills = 0;
        breakChain();
        gapTotal = gaps = 0;
        spawnTotal = spawns = 0;
        fightTotal = fights = 0;
    }

    public List<String> summary() {
        long lifetimeKills = highestTier < 0 ? 0 : read("tier-" + TIERS.get(highestTier));
        return List.of(
                recapRow("Session", average(spawnTotal, spawns), average(fightTotal, fights), sessionKills, pace(gaps, gapTotal)),
                recapRow("All-time", average(read("spawn-total"), read("spawns")), average(read("fight-total"), read("fights")), lifetimeKills,
                        pace(read("gaps"), read("gap-total"))),
                "Best (10+ kills)  " + bestAverage("spawn", spawnTotal, spawns) + " / " + bestAverage("kill", fightTotal, fights));
    }

    private static String recapRow(String label, String spawn, String kill, long kills, String rate) {
        return label + "  " + spawn + " / " + kill + "  ·  " + kills + (kills == 1 ? " kill" : " kills")
                + "  ·  " + rate + "/h";
    }

    private String bestAverage(String phase, long sum, long count) {
        Long best = recordValue("best-session-avg-tenths-" + phase);
        if (sessionKills >= 10 && count > 0) {
            long current = averageTenths(sum, count);
            best = best == null ? current : Math.min(best, current);
        }
        return best == null ? "—" : formatTenths(best);
    }

    private Long recordValue(String key) {
        return totals.containsKey(storageKey(key)) ? Long.valueOf(totals.getProperty(storageKey(key))) : null;
    }

    // A saved live session ends on restart or reconnect. Promote only its final averages.
    private void finishSessionRecords() {
        for (String phase : List.of("spawn", "kill")) {
            String currentKey = "current-session-avg-tenths-" + phase;
            Long current = recordValue(currentKey);
            if (current == null) continue;
            String bestKey = "best-session-avg-tenths-" + phase;
            Long best = recordValue(bestKey);
            if (best == null || current < best) totals.setProperty(storageKey(bestKey), current.toString());
            totals.remove(storageKey(currentKey));
            dirty = true;
        }
    }

    private void snapshotSession() {
        if (sessionKills >= 10) {
            snapshotAverage("spawn", spawnTotal, spawns);
            snapshotAverage("kill", fightTotal, fights);
        }
    }

    private void snapshotAverage(String phase, long sum, long count) {
        if (count > 0) totals.setProperty(storageKey("current-session-avg-tenths-" + phase), Long.toString(averageTenths(sum, count)));
    }

    private static String pace(long intervals, long elapsed) {
        return elapsed > 0 ? String.format(Locale.ROOT, "%.1f", intervals * 3_600_000.0 / elapsed) : "—";
    }

    private static long averageTenths(long sum, long count) {
        return Math.round((double) sum / count / 100);
    }

    private static String average(long sum, long count) {
        return count == 0 ? "—" : formatTenths(averageTenths(sum, count));
    }

    private static String formatTenths(long tenths) {
        if (tenths < 600) return String.format(Locale.ROOT, "%d.%ds", tenths / 10, tenths % 10);
        return String.format(Locale.ROOT, "%dm %02d.%ds", tenths / 600, tenths / 10 % 60, tenths % 10);
    }

    private String storageKey(String name) {
        if (name.startsWith("tier-")) return name;
        return (highestTier < 0 ? "unranked" : TIERS.get(highestTier)) + "." + name;
    }

    private long read(String key) {
        try {
            return Math.max(0, Long.parseLong(totals.getProperty(storageKey(key), "0")));
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private void add(String key, long amount) {
        totals.setProperty(storageKey(key), Long.toString(read(key) + amount));
    }

    public void save() throws IOException {
        if (!dirty) return;
        snapshotSession();
        Path directory = file.toAbsolutePath().getParent();
        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, "vellum-" + type.command() + "-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(temporary)) {
                totals.store(writer, "Vellum " + type.label + " Slayer recap");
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
