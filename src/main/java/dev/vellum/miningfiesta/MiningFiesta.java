package dev.vellum.miningfiesta;

import dev.vellum.settings.IntegerSettings;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Pattern;

public final class MiningFiesta {
    public record Summary(int glossyGemstones, int refinedMinerals) {}

    private static final long SKYBLOCK_EPOCH = 1_560_275_700L;
    private static final int DAY_SECONDS = 20 * 60;
    private static final int YEAR_SECONDS = 372 * DAY_SECONDS;
    // Hypixel batches sack changes before sending the hover summary.
    private static final int SACK_REPORT_WINDOW_SECONDS = 60;
    // The election closes at midnight on Late Spring 27.
    private static final long FIRST_TERM_BOUNDARY = SKYBLOCK_EPOCH + (2 * 31 + 26) * DAY_SECONDS;
    private static final Pattern ADDITION = Pattern.compile(
            "\\+([0-9][0-9,]{0,9}) (Glossy Gemstone|Refined Mineral)(?: \\([^\\r\\n]*\\))?");

    private enum Counter implements IntegerSettings.Option {
        TERM, GLOSSY, MINERALS;

        public int min() { return 0; }
        public int max() { return Integer.MAX_VALUE; }
        public int defaultValue() { return 0; }
    }

    private final IntegerSettings<Counter> totals;

    public MiningFiesta(Path file) {
        totals = new IntegerSettings<>(file, Counter.class);
    }

    public void observeSackAdditions(String hover, long timestamp, long lastMiningInput) throws IOException {
        long secondsSinceMining = timestamp - lastMiningInput;
        if (secondsSinceMining < 0 || secondsSinceMining > SACK_REPORT_WINDOW_SECONDS
                || !hover.startsWith("Added items:\n")) return;
        for (String line : hover.split("\\R")) {
            var addition = ADDITION.matcher(line.strip());
            if (!addition.matches()) continue;
            updateTerm(timestamp);
            var counter = addition.group(2).equals("Glossy Gemstone") ? Counter.GLOSSY : Counter.MINERALS;
            long amount = Long.parseLong(addition.group(1).replace(",", ""));
            totals.set(counter, (int) Math.min(Integer.MAX_VALUE, totals.get(counter) + amount));
        }
        totals.save();
    }

    public String reply(String command, long timestamp) {
        return reply(command, timestamp, true);
    }

    public String reply(String command, long timestamp, boolean scoreboardAvailable) {
        return reply(command, timestamp, scoreboardAvailable, true, true);
    }

    public String reply(String command, long timestamp, boolean scoreboardAvailable, boolean glossy, boolean minerals) {
        Counter counter = switch (command.strip().toLowerCase(Locale.ROOT)) {
            case "!glossy" -> glossy ? Counter.GLOSSY : null;
            case "!minerals", "!mineral" -> minerals ? Counter.MINERALS : null;
            default -> null;
        };
        if (counter == null) return "";
        String label = "[vellum] " + counter.name().toLowerCase(Locale.ROOT) + ": ";
        if (totals.get(Counter.TERM) == termAt(timestamp)) return label + totals.get(counter);
        return label + (scoreboardAvailable ? "0" : "no saved total for this term");
    }

    public Summary summary(long timestamp) {
        if (totals.get(Counter.TERM) != termAt(timestamp)) return new Summary(0, 0);
        return new Summary(totals.get(Counter.GLOSSY), totals.get(Counter.MINERALS));
    }

    private static int termAt(long timestamp) {
        return (int) Math.floorDiv(timestamp - FIRST_TERM_BOUNDARY, YEAR_SECONDS) + 1;
    }

    private void updateTerm(long timestamp) {
        int term = termAt(timestamp);
        if (totals.get(Counter.TERM) == term) return;
        totals.set(Counter.TERM, term);
        totals.set(Counter.GLOSSY, 0);
        totals.set(Counter.MINERALS, 0);
    }
}
