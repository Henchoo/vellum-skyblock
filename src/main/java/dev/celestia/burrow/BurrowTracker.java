package dev.celestia.burrow;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.regex.Pattern;

public final class BurrowTracker {
    private static final long HOUR = Duration.ofHours(1).toMillis();
    private static final long WINDOW = 3 * HOUR;
    private static final long AFK_TIMEOUT = Duration.ofMinutes(1).toMillis();
    private static final String ACTIVE_TIME_HEADER = "active-millis ";
    private static final Pattern DIG_MESSAGE = Pattern.compile(
            "(?:You dug out a Griffin Burrow!|You finished the Griffin burrow chain!) \\(\\d+/\\d+\\)");
    private static final Pattern MOB_MESSAGE = Pattern.compile(
            "(?:Danger|Oi|Uh oh|Woah|Yikes|Good Grief)! You dug out an? [^!]+!");

    private final Deque<Long> digs = new ArrayDeque<>();
    private long activeMillis;
    private Long lastActivity;

    public record Summary(int count, double perHour, long elapsedMillis) {}

    public static boolean isDigMessage(String message) {
        return DIG_MESSAGE.matcher(message.strip()).matches();
    }

    public static boolean isMobMessage(String message) {
        return MOB_MESSAGE.matcher(message.strip()).matches();
    }

    public void record(long now, boolean completedDig) {
        activeMillis = timeAt(now);
        lastActivity = now;
        prune();
        if (completedDig) digs.addLast(activeMillis);
    }

    public void pause(long now) {
        activeMillis = timeAt(now);
        lastActivity = null;
        prune();
    }

    public Summary summarize(long now) {
        long time = timeAt(now);
        long elapsed = Math.min(time, WINDOW);
        int count = (int) digs.stream().filter(dig -> dig > time - WINDOW).count();
        double perHour = elapsed == 0 ? 0 : count * (double) HOUR / elapsed;
        return new Summary(count, perHour, elapsed);
    }

    private long timeAt(long now) {
        if (lastActivity == null) return activeMillis;
        long gap = now - lastActivity;
        // The tail is provisional until another Diana event or a disconnect confirms it.
        return gap >= 0 && gap < AFK_TIMEOUT ? activeMillis + gap : activeMillis;
    }

    private void prune() {
        while (!digs.isEmpty() && digs.getFirst() <= activeMillis - WINDOW) digs.removeFirst();
    }

    public void load(Path file) throws IOException {
        if (!Files.isRegularFile(file)) return;
        var lines = Files.readAllLines(file);
        if (lines.isEmpty()) return;
        String header = lines.getFirst();
        boolean legacy = !header.startsWith(ACTIVE_TIME_HEADER);
        long time = legacy ? 0 : Long.parseLong(header.substring(ACTIVE_TIME_HEADER.length()));
        long previous = Long.parseLong(legacy ? header : "0");
        if (time < 0) throw new IllegalArgumentException("Negative active time");
        Deque<Long> restored = new ArrayDeque<>();
        for (String line : lines.subList(1, lines.size())) {
            long dig = Long.parseLong(line);
            if (dig < previous || (!legacy && dig > time)) {
                throw new IllegalArgumentException("Invalid burrow timestamp");
            }
            if (legacy && dig - previous < AFK_TIMEOUT) time += dig - previous;
            restored.addLast(legacy ? time : dig);
            previous = dig;
        }
        activeMillis = time;
        lastActivity = null;
        digs.clear();
        digs.addAll(restored);
        prune();
    }

    public void save(Path file) throws IOException {
        var lines = new ArrayList<String>(digs.size() + 1);
        lines.add(ACTIVE_TIME_HEADER + activeMillis);
        digs.forEach(time -> lines.add(Long.toString(time)));
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(temp, lines);
        Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }
}
