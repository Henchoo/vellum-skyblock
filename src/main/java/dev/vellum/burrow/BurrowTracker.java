package dev.vellum.burrow;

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
    private static final Pattern DIG_MESSAGE = Pattern.compile(
            "(?:You dug out a Griffin Burrow!|You finished the Griffin burrow chain!) \\(\\d+/\\d+\\)");

    private final Deque<Long> digs = new ArrayDeque<>();
    private long startedAt;

    public record Summary(int count, double perHour, long elapsedMillis) {}

    public static boolean isDigMessage(String message) {
        return DIG_MESSAGE.matcher(message.strip()).matches();
    }

    public void record(long now) {
        prune(now);
        if (digs.isEmpty()) startedAt = now;
        digs.addLast(now);
    }

    public Summary summarize(long now) {
        prune(now);
        long elapsed = digs.isEmpty() ? 0 : Math.clamp(now - startedAt, 0, WINDOW);
        double perHour = elapsed == 0 ? 0 : digs.size() * (double) HOUR / elapsed;
        return new Summary(digs.size(), perHour, elapsed);
    }

    private void prune(long now) {
        while (!digs.isEmpty() && digs.getFirst() <= now - WINDOW) digs.removeFirst();
    }

    public void load(Path file, long now) throws IOException {
        if (!Files.isRegularFile(file)) return;
        var lines = Files.readAllLines(file);
        if (lines.isEmpty()) return;
        long start = Long.parseLong(lines.getFirst());
        Deque<Long> restored = new ArrayDeque<>();
        for (String line : lines.subList(1, lines.size())) {
            long time = Long.parseLong(line);
            if (time > now - WINDOW && time <= now) restored.addLast(time);
        }
        digs.clear();
        restored.stream().sorted().forEach(digs::addLast);
        if (!digs.isEmpty()) startedAt = Math.clamp(start, now - WINDOW, digs.getFirst());
    }

    public void save(Path file) throws IOException {
        var lines = new ArrayList<String>(digs.size() + 1);
        lines.add(Long.toString(startedAt));
        digs.forEach(time -> lines.add(Long.toString(time)));
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(temp, lines);
        Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }
}
