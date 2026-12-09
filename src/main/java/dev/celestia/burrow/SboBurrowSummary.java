package dev.celestia.burrow;

import java.time.Duration;
import java.util.Optional;

public record SboBurrowSummary(int count, long playtimeMillis) {
    private static final long HOUR_MILLIS = Duration.ofHours(1).toMillis();

    public double perHour() {
        return playtimeMillis > 0 ? count * (double) HOUR_MILLIS / playtimeMillis : 0;
    }

    public static Optional<SboBurrowSummary> read() throws ReflectiveOperationException {
        // SBO is optional. Read its current mayor tracker from memory so resets and new digs show immediately.
        var dataManager = Class.forName("net.sbo.mod.utils.data.DataManager", false,
                SboBurrowSummary.class.getClassLoader());
        var mayor = dataManager.getField("dianaTrackerMayorData").get(null);
        if (mayor == null) return Optional.empty();
        var items = mayor.getClass().getMethod("getItems").invoke(mayor);
        var itemType = items.getClass();
        int count = (Integer) itemType.getMethod("getTOTAL_BURROWS").invoke(items);
        long playtime = (Long) itemType.getMethod("getTIME").invoke(items);
        return Optional.of(new SboBurrowSummary(count, playtime));
    }
}
