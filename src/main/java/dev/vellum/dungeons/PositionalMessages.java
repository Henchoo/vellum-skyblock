package dev.vellum.dungeons;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.regex.Pattern;

public final class PositionalMessages {
    private static final Pattern FLOOR_SEVEN_BOSS = Pattern.compile(
            "\\[BOSS\\] (?:Maxor|Storm|Goldor|Necron|Wither King): ");

    private enum BossRun { WAITING, ACTIVE, ENDED }

    public enum Route { PREDEV, DEVICES }

    public enum Trigger {
        I4("At I4"), SS("At SS"), HIGH_EE2("At HEE2"), EE2("At EE2"),
        EE2_SAFE("At EE2 safe spot"), EE3("At EE3"), EE3_SAFE("At EE3 safe spot"),
        ARROWS("At arrows align"), ENTERING_CORE("Entering core"), OUTSIDE_CORE("Outside core"),
        CORE("In core"), P4("At P4"), MID("At mid"), P5_MID("At P5 mid");

        private final String defaultMessage;

        Trigger(String defaultMessage) {
            this.defaultMessage = defaultMessage;
        }

        public String defaultMessage() {
            return defaultMessage;
        }

    }

    private record Zone(Trigger trigger, double x, double y, double z, double radius) {
        boolean contains(double playerX, double playerY, double playerZ) {
            double dx = playerX - x;
            double dy = playerY - y;
            double dz = playerZ - z;
            return dx * dx + dy * dy + dz * dz <= radius * radius;
        }
    }

    // Predev route: https://www.youtube.com/watch?v=IJkkO7MBhrA
    private static final List<Zone> PREDEV = List.of(
            new Zone(Trigger.SS, 108, 120, 94, 2),
            new Zone(Trigger.HIGH_EE2, 60.5, 132, 140.5, 2),
            new Zone(Trigger.EE2, 58, 109, 131, 1),
            new Zone(Trigger.EE2_SAFE, 48.5, 109, 121.5, 1),
            new Zone(Trigger.ARROWS, 0.5, 120, 77.5, 2),
            new Zone(Trigger.I4, 63.5, 127, 35.5, 2),
            new Zone(Trigger.OUTSIDE_CORE, 54.5, 115, 52.5, 1),
            new Zone(Trigger.CORE, 54.5, 114, 62.5, 2),
            new Zone(Trigger.P4, 54.5, 64, 114.5, 2),
            new Zone(Trigger.P5_MID, 54.5, 5, 76.5, 2.5));
    // Device presets: https://www.youtube.com/watch?v=VbyEps3gGVc
    private static final List<Zone> DEVICES = deviceZones();

    private static List<Zone> deviceZones() {
        var zones = new ArrayList<>(List.of(
                new Zone(Trigger.SS, 108, 120, 94, 1.5),
                new Zone(Trigger.EE2, 58, 109, 131, 1.5),
                new Zone(Trigger.HIGH_EE2, 60.5, 132, 139.5, 1.5),
                new Zone(Trigger.EE3, 2, 109, 104, 1.5),
                new Zone(Trigger.ARROWS, -0.5, 120, 77.5, 1.5),
                new Zone(Trigger.ENTERING_CORE, 58.5, 123, 122.5, 0.3),
                new Zone(Trigger.CORE, 54.5, 115, 50.5, 1.5),
                new Zone(Trigger.I4, 63.5, 127, 35.5, 1.5),
                new Zone(Trigger.MID, 54.5, 65, 76.5, 7.5),
                new Zone(Trigger.P5_MID, 54.5, 5, 76.5, 3)));
        for (double x : new double[] {69.5, 67.5, 48.5, 46.5}) {
            zones.add(new Zone(Trigger.EE2_SAFE, x, 109, 121.5, 0.4999));
        }
        for (double z = 91.5; z <= 99.5; z++) {
            zones.add(new Zone(Trigger.EE3_SAFE, 18.5, 121.5, z, 0.45));
        }
        return List.copyOf(zones);
    }

    private final EnumSet<Trigger> inside = EnumSet.noneOf(Trigger.class);
    private Route previousRoute;
    private BossRun bossRun = BossRun.WAITING;

    public void observeChat(String message) {
        String line = message.strip();
        if (line.startsWith("Team Score:")) {
            bossRun = BossRun.ENDED;
            reset();
        } else if (line.equals("[NPC] Mort: Here, I found this map when I first entered the dungeon.")) {
            resetRun();
        } else if (bossRun == BossRun.WAITING && FLOOR_SEVEN_BOSS.matcher(line).lookingAt()) {
            bossRun = BossRun.ACTIVE;
        }
    }

    public boolean inBossRun() {
        return bossRun == BossRun.ACTIVE;
    }

    public void resetRun() {
        bossRun = BossRun.WAITING;
        reset();
    }

    public List<Trigger> enter(Route route, double x, double y, double z) {
        if (route != previousRoute) {
            inside.clear();
            previousRoute = route;
        }
        var current = EnumSet.noneOf(Trigger.class);
        for (var zone : route == Route.PREDEV ? PREDEV : DEVICES) {
            if (zone.contains(x, y, z)) current.add(zone.trigger());
        }
        var entered = current.clone();
        entered.removeAll(inside);
        inside.clear();
        inside.addAll(current);
        return List.copyOf(entered);
    }

    public void reset() {
        inside.clear();
    }
}
