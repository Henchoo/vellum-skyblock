package dev.vellum.slayer;

import dev.vellum.chattabs.ChatChannel;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;

public final class SlayerDrops {
    // Only these drops have a verified one-item-per-boss quantity for historical totals.
    private static final Map<SlayerRecap.Type, Set<String>> HISTORICAL_SINGLE_DROPS = Map.of(
            SlayerRecap.Type.WOLF, Set.of("Bowl of Fresh Air", "Butcher VI", "Celeste Dye", "Couture Rune",
                    "Critical VI", "Ever Regenerating Heart", "Furball", "Golden Tooth", "Grizzly Salmon", "Nature Spirit",
                    "Overflux Capacitor", "Packmaster Shard", "Plasma Nucleus", "Pointy Eye", "Red Claw Egg",
                    "Slayen't Ring", "Soul of the Omega", "Spirit Rune"),
            SlayerRecap.Type.ENDERMAN, Set.of("Judgement Core"),
            SlayerRecap.Type.ZOMBIE, Set.of("Warden Heart"));
    private static final String HAMSTER_WHEEL = "Hamster Wheel";
    private record StackSizes(SlayerRecap.Type boss, int... byTier) {}

    // Amounts by tier, with zero for tiers without the drop. See the boss loot tables linked below.
    private static final Map<String, StackSizes> FIXED_STACK_SIZES = Map.of(
            HAMSTER_WHEEL, new StackSizes(SlayerRecap.Type.WOLF, 0, 1, 2, 3, 4),
            "Toxic Arrow Poison", new StackSizes(SlayerRecap.Type.SPIDER, 0, 8, 16, 32, 64),
            "Twilight Arrow Poison", new StackSizes(SlayerRecap.Type.ENDERMAN, 0, 16, 32, 64, 0),
            "Enchanted Blaze Powder", new StackSizes(SlayerRecap.Type.BLAZE, 0, 2, 8, 16, 0),
            "Gabagool Distillate", new StackSizes(SlayerRecap.Type.BLAZE, 0, 4, 16, 32, 0),
            "Foul Flesh", new StackSizes(SlayerRecap.Type.ZOMBIE, 0, 1, 1, 2, 3));
    private static final Set<String> VARIABLE_STACKS = Set.of("Revenant Flesh", "Tarantula Web", "Wolf Tooth",
            "Null Sphere", "Derelict Ashe", "Coven Seal", "Fine Opal Gemstone");
    private static final Set<String> UPGRADED_TOKENS = Set.of("Revenant Viscera", "Tarantula Silk", "Golden Tooth");
    // Live boss loot tables: https://hypixelskyblock.minecraft.wiki/w/Slayer
    // Hypixel announces drops with a base chance of 5% or less.
    private static final Map<SlayerRecap.Type, Set<String>> DROPS = Map.of(
            SlayerRecap.Type.ZOMBIE, Set.of(
                    "Matcha Dye",
                    "Undead Catalyst",
                    "Revenant Catalyst",
                    "Pestilence Rune",
                    "Revenant Shard",
                    "Smite VI",
                    "Beheaded Horror",
                    "Paragon Shard",
                    "Snake Rune",
                    "Festering Maggot",
                    "Scythe Blade",
                    "Shredded Sinew",
                    "Severed Hand",
                    "Warden Heart"),
            SlayerRecap.Type.SPIDER, Set.of(
                    "Toxic Arrow Poison",
                    "Tarantula Silk",
                    "Brick Red Dye",
                    "Spider Catalyst",
                    "Bite Rune",
                    "Tarantula Catalyst",
                    "Bane of Arthropods VI",
                    "Fly Swatter",
                    "Tarantula Talisman",
                    "Paragon Shard",
                    "Darkness Within Rune",
                    "Vial of Venom",
                    "Digested Mosquito",
                    "Primordial Shard",
                    "Shriveled Wasp",
                    "Ensnared Snail",
                    "Primordial Eye"),
            SlayerRecap.Type.WOLF, Set.of(
                    HAMSTER_WHEEL,
                    "Celeste Dye",
                    "Spirit Rune",
                    "Furball",
                    "Critical VI",
                    "Red Claw Egg",
                    "Paragon Shard",
                    "Couture Rune",
                    "Grizzly Salmon",
                    "Overflux Capacitor",
                    "Butcher VI",
                    "Slayen't Ring",
                    "Bowl of Fresh Air",
                    "Packmaster Shard",
                    "Ever Regenerating Heart",
                    "Nature Spirit",
                    "Pointy Eye",
                    "Soul of the Omega",
                    "Plasma Nucleus"),
            SlayerRecap.Type.ENDERMAN, Set.of(
                    "Twilight Arrow Poison",
                    "Null Atom",
                    "Byzantium Dye",
                    "Summoning Eye",
                    "Endersnake Rune",
                    "Mana Steal I",
                    "Transmission Tuner",
                    "Hazmat Enderman",
                    "Big Brain III",
                    "Pocket Espresso Machine",
                    "Smarty Pants I",
                    "End Rune",
                    "Handy Blood Chalice",
                    "Paragon Shard",
                    "Sinful Dice",
                    "Exceedingly Rare Ender Artifact Upgrade",
                    "Etherwarp Merger",
                    "Void Conqueror Enderman Skin",
                    "Enchant Rune",
                    "End Stone Idol",
                    "Judgement Core"),
            SlayerRecap.Type.BLAZE, Set.of(
                    "Enchanted Blaze Powder",
                    "Bundle of Magma Arrows",
                    "Gabagool Distillate",
                    "Flame Dye",
                    "Wisp's Ice-Flavored Water I Splash Potion",
                    "Lavatears Rune",
                    "Mana Disintegrator",
                    "Scorched Books",
                    "Kelvin Inverter",
                    "Inferno Demonlord Shard",
                    "Scorched Power Crystal",
                    "Archfiend Dice",
                    "Smoldering VI",
                    "Fine Opal Gemstone",
                    "Paragon Shard",
                    "Duplex I",
                    "Fiery Burst Rune",
                    "High Class Archfiend Dice",
                    "Subzero Inverter",
                    "Wilson's Engineering Plans",
                    "Sharpness VII"),
            SlayerRecap.Type.VAMPIRE, Set.of(
                    "Guardian Lucky Block",
                    "Sangria Dye",
                    "McGrubber's Burger",
                    "Unfanged Vampire Part",
                    "The One"));
    private static final Map<SlayerRecap.Type, Set<String>> COMMON_DROPS = Map.of(
            SlayerRecap.Type.ZOMBIE, Set.of("Revenant Flesh", "Foul Flesh", "Revenant Viscera"),
            SlayerRecap.Type.SPIDER, Set.of("Tarantula Web"),
            SlayerRecap.Type.WOLF, Set.of("Wolf Tooth", "Golden Tooth"),
            SlayerRecap.Type.ENDERMAN, Set.of("Null Sphere"),
            SlayerRecap.Type.BLAZE, Set.of("Derelict Ashe"),
            SlayerRecap.Type.VAMPIRE, Set.of("Coven Seal", "Quantum III", "Soultwist Rune",
                    "Bubba Blister", "Fang-tastic Chocolate Chip"));
    private static final long DROP_WINDOW_MILLIS = 5_000;
    private static final long BEFORE_COMPLETION_MILLIS = 1_000;
    private static final long ANNOUNCEMENT_GRACE_MILLIS = 15_000;
    private static final long SACK_WINDOW_MILLIS = 60_000;
    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-or]");
    private static final Pattern KEY_SEPARATORS = Pattern.compile("[^a-z0-9]+");
    private static final Pattern ANNOUNCEMENT = Pattern.compile(
            "(?:(?:(?:VERY|CRAZY|INSANE) )?RARE|INSANE) DROP!\\s+(.+?)(?:\\s+\\([+\\d][^()]*Magic Find\\))?");
    private static final Pattern BOOK = Pattern.compile(
            "(?:Enchanted Book(?: Bundle)?\\s*\\((.+)\\)|Enchanted Book(?: Bundle)?: (.+))");
    private static final Pattern QUANTITY = Pattern.compile("([1-9][0-9]{0,5})x\\s+(.+)");
    private static final Pattern SACK_ADDITION = Pattern.compile("\\+([0-9][0-9,]{0,9}) (.+?)(?: \\([^()]*\\))?");
    private static final Pattern SINCE_REQUEST = Pattern.compile("!since\\s+(.+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern EMBLEM_XP = Pattern.compile("(.+) XP: [0-9][0-9,]*");
    private static final Pattern EMBLEM_KILLS = Pattern.compile("Total Tier ([1-5]) Kills: ([0-9][0-9,]*)");
    private static final Map<String, String> NAMES = new HashMap<>();
    private static final Map<String, String> COMMON_NAMES = new HashMap<>();
    private static final Map<String, String> REQUEST_ALIASES;

    static {
        DROPS.values().forEach(names -> names.forEach(name -> {
            NAMES.put(key(name), name);
            if (name.endsWith(" Rune")) NAMES.put(key(name + " I"), name);
        }));
        COMMON_DROPS.values().forEach(names -> names.forEach(name -> COMMON_NAMES.put(key(name), name)));
        COMMON_NAMES.put("soultwistrunei", "Soultwist Rune");
        COMMON_NAMES.put("enchantedbookbundlequantum", "Quantum III");
        COMMON_NAMES.put("enchantedbookbundlequantumiii", "Quantum III");
        NAMES.putAll(COMMON_NAMES);
        NAMES.put("core", "Judgement Core");
        NAMES.put("judgmentcore", "Judgement Core");
        NAMES.put("warden", "Warden Heart");
        NAMES.put("overflux", "Overflux Capacitor");
        NAMES.put("duplex", "Duplex I");
        NAMES.put("theoneiv", "The One");
        NAMES.put("grizzlybait", "Grizzly Salmon");
        NAMES.put("shardoftheshredded", "Shredded Sinew");
        NAMES.put("enderartifactupgrader", "Exceedingly Rare Ender Artifact Upgrade");
        NAMES.put("quantum", "Quantum III");
        NAMES.put("revflesh", "Revenant Flesh");
        REQUEST_ALIASES = buildRequestAliases();
    }

    private static Map<String, String> buildRequestAliases() {
        var aliases = new HashMap<String, String>();
        var ambiguous = new HashSet<String>();
        for (String name : new HashSet<>(NAMES.values())) {
            var initials = new StringBuilder();
            for (String word : name.split("[ -]+")) {
                String normalized = key(word);
                initials.append(normalized.charAt(0));
                for (int length = 4; length <= normalized.length(); length++) {
                    addAlias(aliases, ambiguous, normalized.substring(0, length), name);
                }
            }
            if (initials.length() > 1) addAlias(aliases, ambiguous, initials.toString(), name);
        }
        ambiguous.forEach(aliases::remove);
        aliases.putAll(NAMES);
        aliases.remove("core"); // Require a specific drop name or alias in party chat.
        aliases.put("heart", "Warden Heart");
        return Map.copyOf(aliases);
    }

    private static void addAlias(Map<String, String> aliases, Set<String> ambiguous, String alias, String name) {
        String previous = aliases.putIfAbsent(alias, name);
        if (previous != null && !previous.equals(name)) ambiguous.add(alias);
    }

    private final Path file;
    private final Properties totals = new Properties();
    private final ArrayList<PendingDrop> pending = new ArrayList<>();
    private final Map<SlayerRecap.Type, Long> lastCompletion = new EnumMap<>(SlayerRecap.Type.class);
    private final Map<SlayerRecap.Type, Integer> recapTiers = new EnumMap<>(SlayerRecap.Type.class);
    private final Map<String, SackTransfers> sackTransfers = new HashMap<>();
    private Map<String, Integer> inventory;
    private SlayerRecap.Type boss;
    private int bossTier;
    private Long completion;
    private boolean awaitingSpawn;
    private Long pendingCompletion;
    private boolean cocooned;

    private record PendingDrop(String name, long amount, long time, boolean announcedDuringCocoon,
                               boolean highRarityAnnouncement) {}

    private static final class SackTransfers {
        long inventoryRemoved;
        long removalTime;
        long sackAmount;
        long previousDropKill;
        long sackDropKill;
        boolean sackAddedDropKill;
        long sackTime;
    }

    public SlayerDrops(Path file) {
        this.file = file;
    }

    public void load() throws IOException {
        if (Files.notExists(file)) return;
        var saved = new Properties();
        try (var reader = Files.newBufferedReader(file)) {
            saved.load(reader);
        }
        totals.putAll(saved);
        for (var type : SlayerRecap.Type.values()) {
            totals.putIfAbsent(rateStartKey(type), Long.toString(readCount(killKey(type))));
            if (readCount(rateStartKey(type)) > 0) {
                seedSingleDrops(type, Math.max(emblemKillTotal(type),
                        (double) readCount(killKey(type)) + readCount(rateRecapExtraKey(type))));
            }
        }
    }

    public String partyReply(String message) {
        String request = ChatChannel.partyMessage(message).strip();
        if (!request.startsWith("!")) return null;
        var since = SINCE_REQUEST.matcher(request);
        if (since.matches()) {
            String name = REQUEST_ALIASES.get(key(since.group(1)));
            return name == null ? null : sinceReply(name);
        }
        String alias = key(request.substring(1));
        if (alias.equals("brain")) return null; // SBO handles this party command.
        String name = REQUEST_ALIASES.get(alias);
        return name == null ? null : dropReply(name);
    }

    public record ManualAdjustment(String name, String summary) {}

    public ManualAdjustment adjustManualDrops(String item, int change) throws IOException {
        return adjustManualDrops(item, change, 0);
    }

    public ManualAdjustment adjustManualDrops(String item, int change, int itemsPerDrop) throws IOException {
        return adjustManualDrops(item, change, itemsPerDrop, null);
    }

    public static final class FirstDropException extends IllegalArgumentException {
        private FirstDropException(String message) { super(message); }
    }

    public ManualAdjustment adjustManualDrops(String item, int change, int itemsPerDrop, String firstSource) throws IOException {
        String name = REQUEST_ALIASES.get(key(item));
        if (name == null) return null;
        String dropProperty = manualDropsKey(name);
        String sizeProperty = manualStackSizeKey(name);
        long manualItems = readCount(dropProperty);
        long savedSize = readCount(sizeProperty);
        long stackSize = itemsPerDrop > 0 ? itemsPerDrop : manualStackSize(name);
        String marker = "manualFirst." + key(name);
        String previousMarker = totals.getProperty(marker);
        SlayerRecap.Type firstBoss = null;
        if (firstSource != null) {
            if (count(name) > 0 || manualItems > 0 || previousMarker != null) {
                throw new FirstDropException("This drop already has a recorded count.");
            }
            if (change <= 0 || (stackSize > 0 && change != stackSize)) {
                throw new FirstDropException("For a first drop, enter the number of items from one boss kill.");
            }
            firstBoss = firstDropBoss(name, firstSource);
        }
        if (change > 0) {
            if (stackSize == 0 || (savedSize > 0 && savedSize != stackSize && manualItems > 0)) {
                throw new IllegalArgumentException("A matching stack size is required");
            }
            var sample = rateSample(name);
            if (manualItems > Long.MAX_VALUE - count(name) - change
                    || sample.dropKills() + (manualItems + change) / stackSize > sample.kills()) {
                throw new IllegalStateException("Not enough tracked kills for these drops");
            }
        } else if (manualItems < -(long) change) {
            throw new IllegalStateException("Not enough manual entries to remove");
        }
        long updatedItems = manualItems + change;
        if (firstBoss != null) {
            totals.setProperty(marker, firstBoss.command() + ":" + readCount(killKey(firstBoss)));
        } else if (updatedItems < stackSize || updatedItems == 0) {
            totals.remove(marker);
        }
        totals.setProperty(dropProperty, Long.toString(updatedItems));
        if (updatedItems == 0) totals.remove(sizeProperty);
        else if (change > 0) totals.setProperty(sizeProperty, Long.toString(stackSize));
        try {
            save();
        } catch (IOException exception) {
            if (previousMarker == null) totals.remove(marker);
            else totals.setProperty(marker, previousMarker);
            totals.setProperty(dropProperty, Long.toString(manualItems));
            if (savedSize == 0) totals.remove(sizeProperty);
            else totals.setProperty(sizeProperty, Long.toString(savedSize));
            throw exception;
        }
        return new ManualAdjustment(name, dropReply(name));
    }

    private SlayerRecap.Type firstDropBoss(String name, String source) {
        SlayerRecap.Type selected = null;
        long newest = Long.MIN_VALUE;
        boolean tied = false;
        for (var type : SlayerRecap.Type.values()) {
            if (!DROPS.get(type).contains(name) && !COMMON_DROPS.get(type).contains(name)) continue;
            if (!source.isEmpty() && !type.command().equalsIgnoreCase(source)) continue;
            if (hasEmblemTotal(type) ? emblemKillTotal(type) == 0 : readCount(killKey(type)) == 0
                    && readCount(rateRecapExtraKey(type)) == 0 && readCount(manualBossesKey(type)) == 0) continue;
            long time = lastCompletion.getOrDefault(type, Long.MIN_VALUE);
            if (selected == null || time > newest) {
                selected = type;
                newest = time;
                tied = false;
            } else if (time == newest) {
                tied = true;
            }
        }
        if (selected == null) throw new FirstDropException("This drop needs a recorded kill of an eligible boss.");
        if (tied) throw new FirstDropException("Specify which boss dropped it after first, for example: first wolf");
        return selected;
    }

    public ManualAdjustment adjustManualBosses(String bossName, int change) throws IOException {
        String requested = key(bossName);
        for (var type : SlayerRecap.Type.values()) {
            if (requested.equals(type.command()) || requested.equals(key(type.bossName))
                    || type == SlayerRecap.Type.WOLF && (requested.equals("sven") || requested.equals("packmastersoul"))) {
                return adjustManualBosses(type, change);
            }
        }
        return null;
    }

    private ManualAdjustment adjustManualBosses(SlayerRecap.Type type, int change) throws IOException {
        if (hasEmblemTotal(type)) {
            throw new IllegalArgumentException("The Emblems menu supplies this kill total");
        }
        String property = manualBossesKey(type);
        long manualBosses = readCount(property);
        if (change > 0 && manualBosses > Long.MAX_VALUE - change || manualBosses < -(long) change) {
            throw new IllegalStateException("Invalid manual boss count");
        }
        if (change < 0) {
            var names = new HashSet<>(DROPS.get(type));
            names.addAll(COMMON_DROPS.get(type));
            for (String name : names) {
                if (manualBosses + change == 0 && readCount(killKey(type)) == 0
                        && readCount(rateRecapExtraKey(type)) == 0
                        && totals.getProperty("manualFirst." + key(name), "").startsWith(type.command() + ":")) {
                    throw new IllegalStateException("The first drop needs a kill of this boss");
                }
                var sample = rateSample(name);
                if (sample.kills() + change < sample.dropKills() + manualDropEvents(name)) {
                    throw new IllegalStateException("Removing these kills would leave more drops than kills");
                }
            }
        }
        long updated = manualBosses + change;
        totals.setProperty(property, Long.toString(updated));
        try {
            save();
        } catch (IOException exception) {
            totals.setProperty(property, Long.toString(manualBosses));
            throw exception;
        }
        String total = formatRateNumber((double) readCount(killKey(type))
                + readCount(rateRecapExtraKey(type)) + updated);
        return new ManualAdjustment(type.label, type.label + " kills: " + total);
    }

    private String dropReply(String name) {
        long count = count(name);
        long items = Math.min(readCount(manualDropsKey(name)), Long.MAX_VALUE - count);
        boolean quantityOnly = FIXED_STACK_SIZES.containsKey(name) || VARIABLE_STACKS.contains(name)
                || UPGRADED_TOKENS.contains(name)
                || readCount(manualStackSizeKey(name)) > 1 || totals.containsKey(stackDropKey(name));
        return "[Vellum] " + name + ": " + (count + items) + (quantityOnly ? "" : dropRate(name));
    }

    public void setManualDropTier(SlayerRecap.Type type, int onlyTrackedTier) {
        recapTiers.put(type, onlyTrackedTier);
        if (onlyTrackedTier == 0 || !totals.containsKey(rateRecapExtraKey(type))) return;
        double sample = (double) readCount(killKey(type)) + readCount(rateRecapExtraKey(type));
        FIXED_STACK_SIZES.forEach((name, sizes) -> {
            if (sizes.boss() != type) return;
            int stackSize = sizes.byTier()[onlyTrackedTier - 1];
            if (stackSize <= 0) return;
            if (readCount(manualDropsKey(name)) > 0) {
                totals.putIfAbsent(manualStackSizeKey(name), Integer.toString(stackSize));
            }
            long units = count(name);
            if (units % stackSize == 0) seedHistoricalDrops(type, name, units / stackSize, sample);
        });
    }

    private long manualStackSize(String name) {
        long savedSize = readCount(manualStackSizeKey(name));
        if (savedSize > 0) return savedSize;
        var sizes = FIXED_STACK_SIZES.get(name);
        if (sizes == null) return VARIABLE_STACKS.contains(name) ? 0 : 1;
        int tier = recapTiers.getOrDefault(sizes.boss(), 0);
        if (tier > 0) return sizes.byTier()[tier - 1];
        // Older saves can already have a Tier V wheel backfill without a separate manual stack size.
        return HAMSTER_WHEEL.equals(name) && !recapTiers.containsKey(sizes.boss())
                && totals.containsKey(rateHistoricalDropsKey(name)) ? 4 : 0;
    }

    private long manualDropEvents(String name) {
        long stackSize = manualStackSize(name);
        return stackSize == 0 ? 0 : readCount(manualDropsKey(name)) / stackSize;
    }

    public void seedRateHistory(SlayerRecap.Type type, long recapKills, long tierFiveKills) {
        if (recapKills <= 0) return;
        // The two files can cover the same kills. Seed from the larger count once.
        long trackedKills = readCount(killKey(type));
        long sample = Math.max(recapKills, trackedKills);
        totals.putIfAbsent(rateRecapExtraKey(type), Long.toString(sample - trackedKills));
        double historicalSample = (double) trackedKills + readCount(rateRecapExtraKey(type));
        seedSingleDrops(type, historicalSample);
        if (type == SlayerRecap.Type.WOLF && tierFiveKills == recapKills) {
            long wheels = count(HAMSTER_WHEEL);
            // Tier V awards four wheels. The recap can omit lower-tier kills, so this is an estimate.
            if (wheels % 4 == 0) {
                seedHistoricalDrops(type, HAMSTER_WHEEL, wheels / 4, historicalSample);
            }
        }
    }

    private void seedSingleDrops(SlayerRecap.Type type, double kills) {
        for (String name : HISTORICAL_SINGLE_DROPS.getOrDefault(type, Set.of())) {
            seedHistoricalDrops(type, name, count(name), kills);
        }
    }

    private void seedHistoricalDrops(SlayerRecap.Type type, String name, long drops, double kills) {
        long historicalDrops = drops - readCount(rateDropKillsKey(type, name));
        if (historicalDrops >= 0 && drops <= kills) {
            totals.putIfAbsent(rateHistoricalDropsKey(name), Long.toString(historicalDrops));
        }
    }

    private record RateSample(double kills, double dropKills, boolean includesLegacyKills) {}

    private RateSample rateSample(String name) {
        double kills = 0;
        double dropKills = 0;
        boolean includesLegacyKills = false;
        for (var type : SlayerRecap.Type.values()) {
            if (!DROPS.get(type).contains(name) && !COMMON_DROPS.get(type).contains(name)) continue;
            long trackedKills = readCount(killKey(type));
            includesLegacyKills |= readCount(rateStartKey(type)) > 0;
            long recapExtra = readCount(rateRecapExtraKey(type));
            kills += hasEmblemTotal(type) ? emblemKillTotal(type)
                    : (double) trackedKills + recapExtra + readCount(manualBossesKey(type));
            dropKills += readCount(rateDropKillsKey(type, name));
        }
        return new RateSample(kills, dropKills + readCount(rateHistoricalDropsKey(name)), includesLegacyKills);
    }

    private String dropRate(String name) {
        var sample = rateSample(name);
        if (sample.kills() <= 0 || sample.dropKills() > sample.kills()) return "";
        if (sample.includesLegacyKills() && count(name) > sample.dropKills()) return "";
        double manualDrops = Math.min(manualDropEvents(name), Math.max(0, sample.kills() - sample.dropKills()));
        double dropKills = sample.dropKills() + manualDrops;
        if (dropKills == 0) return count(name) > 0 || readCount(manualDropsKey(name)) > 0 ? "" : " (0%)";
        double percentage = 100 * dropKills / sample.kills();
        String percent = percentage < 0.01 ? "<0.01" : formatRateNumber(percentage);
        return " (" + percent + "% - 1/" + formatRateNumber(sample.kills() / dropKills) + ")";
    }

    private static String formatRateNumber(double value) {
        return String.format(Locale.ROOT, "%.2f", value).replaceFirst("\\.?0+$", "");
    }

    private String sinceReply(String name) {
        long dropKill = readCount(dropKillKey(name));
        boolean neverDropped = dropKill == 0 && count(name) == 0;
        String source = totals.getProperty("dropBoss." + key(name));
        SlayerRecap.Type startingBoss = null;
        long startingKills = 0;
        for (var type : SlayerRecap.Type.values()) {
            if (!DROPS.get(type).contains(name) && !COMMON_DROPS.get(type).contains(name)) continue;
            long kills = readCount(killKey(type));
            String marker = totals.getProperty("manualFirst." + key(name));
            String prefix = type.command() + ":";
            if (neverDropped && marker != null && marker.startsWith(prefix)) {
                try {
                    long start = Long.parseLong(marker.substring(prefix.length()));
                    if (start >= 0 && start <= kills) return formatSince(type, name, kills - start);
                } catch (NumberFormatException ignored) {
                    // Fall back to the ordinary since count for an invalid saved marker.
                }
            }
            if (type.command().equals(source) && dropKill > 0 && dropKill <= kills) {
                return formatSince(type, name, kills - dropKill);
            }
            if (neverDropped) {
                if (hasEmblemTotal(type)) {
                    kills = emblemKillTotal(type);
                } else {
                    long extra = readCount(rateRecapExtraKey(type));
                    kills += Math.min(extra, Long.MAX_VALUE - kills);
                    long manualBosses = readCount(manualBossesKey(type));
                    kills += Math.min(manualBosses, Long.MAX_VALUE - kills);
                }
            }
            if (startingBoss == null || kills > startingKills) {
                startingBoss = type;
                startingKills = kills;
            }
        }
        if (neverDropped) startingKills = Math.max(0, startingKills - manualDropEvents(name));
        return startingBoss == null ? null : formatSince(startingBoss, name, startingKills);
    }

    private static String formatSince(SlayerRecap.Type boss, String name, long kills) {
        return "[Vellum] " + boss.bossName + " since " + name + ": " + kills;
    }

    public boolean observeEmblemTooltip(List<String> lore, Map<SlayerRecap.Type, SlayerRecap> recaps) {
        String bossName = null;
        int tier = 0;
        long kills = 0;
        for (String line : lore) {
            String plain = FORMATTING.matcher(line).replaceAll("").strip();
            var xp = EMBLEM_XP.matcher(plain);
            if (xp.matches()) bossName = xp.group(1);
            var total = EMBLEM_KILLS.matcher(plain);
            if (total.matches()) {
                tier = Integer.parseInt(total.group(1));
                try {
                    kills = Long.parseLong(total.group(2).replace(",", ""));
                } catch (NumberFormatException exception) {
                    return false;
                }
            }
        }
        if (bossName == null || tier == 0) return false;
        for (var type : SlayerRecap.Type.values()) {
            if (type.bossName.equals(bossName)) {
                return updateEmblemKills(type, tier, kills, recaps.get(type));
            }
        }
        return false;
    }

    private boolean updateEmblemKills(SlayerRecap.Type type, int tier, long kills, SlayerRecap recap) {
        long previousTier = readCount(emblemKey(type, "Tier"));
        String totalKey = emblemKey(type, "Kills");
        long previousKills = readCount(totalKey);
        if (tier < previousTier || (tier == previousTier && kills <= previousKills)) return false;
        String localKey = emblemKey(type, "LocalKills");
        if (tier == previousTier) {
            // Only the increase in the server counter can overlap with kills we saw after the last import.
            totals.setProperty(localKey, Long.toString(Math.max(0, readCount(localKey) - (kills - previousKills))));
        } else {
            if (previousTier == 0 && recap != null) {
                // Pin each known tier before local observations can increase a lower-tier count.
                for (int otherTier = 1; otherTier <= 5; otherTier++) {
                    if (otherTier == tier) continue;
                    totals.setProperty(emblemKey(type, "Tier" + otherTier + "Kills"),
                            Long.toString(recap.trackedKillsAtTier(otherTier)));
                }
            } else if (previousTier > 0) {
                long previousTierKills = previousKills + Math.min(readCount(localKey), Long.MAX_VALUE - previousKills);
                totals.setProperty(emblemKey(type, "Tier" + previousTier + "Kills"), Long.toString(previousTierKills));
            }
            String incomingTierKey = emblemKey(type, "Tier" + tier + "Kills");
            totals.setProperty(localKey, Long.toString(Math.max(0, readCount(incomingTierKey) - kills)));
            totals.remove(incomingTierKey);
        }
        totals.setProperty(emblemKey(type, "Tier"), Integer.toString(tier));
        totals.setProperty(totalKey, Long.toString(kills));
        return true;
    }

    private boolean hasEmblemTotal(SlayerRecap.Type type) {
        return totals.containsKey(emblemKey(type, "Kills"));
    }

    private long emblemKillTotal(SlayerRecap.Type type) {
        long importedKills = readCount(emblemKey(type, "Kills"));
        long total = importedKills + Math.min(readCount(emblemKey(type, "LocalKills")), Long.MAX_VALUE - importedKills);
        return total + Math.min(emblemOtherTierKills(type), Long.MAX_VALUE - total);
    }

    private long emblemOtherTierKills(SlayerRecap.Type type) {
        long kills = 0;
        for (int tier = 1; tier <= 5; tier++) {
            kills += Math.min(readCount(emblemKey(type, "Tier" + tier + "Kills")), Long.MAX_VALUE - kills);
        }
        return kills;
    }

    private static String emblemKey(SlayerRecap.Type type, String field) {
        return "emblem" + field + "." + type.command();
    }

    public boolean observeChat(String message, long now) {
        String line = FORMATTING.matcher(message).replaceAll("").strip();
        if (completion != null && now - completion > DROP_WINDOW_MILLIS) clearFight();
        if (line.equals("SLAYER QUEST STARTED!")) {
            if (completion == null) clearFight();
            awaitingSpawn = true;
            pendingCompletion = null;
        } else if (line.startsWith("SLAYER BOSS! The ") && line.endsWith(" spawned!")) {
            clearFight();
            pendingCompletion = null;
            for (var type : SlayerRecap.Type.values()) {
                int tier = type.spawnTier(line);
                if (tier >= 0) {
                    boss = type;
                    bossTier = tier + 1;
                    awaitingSpawn = false;
                    break;
                }
            }
        } else if (line.equals("SLAYER QUEST FAILED!")) {
            clearFight();
            awaitingSpawn = false;
            pendingCompletion = null;
        } else if (line.equals("YOU COCOONED YOUR SLAYER BOSS") && boss != null && completion == null) {
            cocooned = true;
        } else if (line.equals("SLAYER QUEST COMPLETE!") && boss != null && completion == null) {
            completion = now;
            recordCompletion(boss, now);
            discardStalePendingDrops(now);
            pending.forEach(this::addFightDrop);
            pending.clear();
            return true;
        } else if (line.equals("SLAYER QUEST COMPLETE!") && awaitingSpawn) {
            if (completion != null) clearFight();
            discardStalePendingDrops(now);
            awaitingSpawn = false;
            pendingCompletion = now;
        }
        if (confirmCompletion(line, now)) return true;
        if (boss == null && !awaitingSpawn && pendingCompletion == null) return false;

        var announcement = ANNOUNCEMENT.matcher(line);
        if (!announcement.matches()) return false;
        String item = announcement.group(1).strip();
        if (item.startsWith("(") && item.endsWith(")")) {
            item = item.substring(1, item.length() - 1).strip();
        }
        long amount = 1;
        var quantity = QUANTITY.matcher(item);
        if (quantity.matches()) {
            amount = Long.parseLong(quantity.group(1));
            item = quantity.group(2);
        }
        var book = BOOK.matcher(item);
        if (book.matches()) item = book.group(1) == null ? book.group(2) : book.group(1);
        String name = NAMES.get(key(item));
        if (name == null || (boss != null && !DROPS.get(boss).contains(name))) return false;
        var drop = new PendingDrop(name, amount, now, cocooned,
                line.startsWith("CRAZY RARE DROP!") || line.startsWith("INSANE"));
        return recordDrop(drop);
    }

    private void recordCompletion(SlayerRecap.Type type, long now) {
        lastCompletion.put(type, now);
        long kills = readCount(killKey(type));
        if (kills < Long.MAX_VALUE) totals.setProperty(killKey(type), Long.toString(kills + 1));
        long emblemTier = readCount(emblemKey(type, "Tier"));
        if (emblemTier > 0) {
            String property = emblemKey(type, bossTier == 0 || bossTier == emblemTier
                    ? "LocalKills" : "Tier" + bossTier + "Kills");
            long localKills = readCount(property);
            if (localKills < Long.MAX_VALUE) totals.setProperty(property, Long.toString(localKills + 1));
        }
    }

    private boolean confirmCompletion(String line, long now) {
        if (pendingCompletion == null) return false;
        if (now - pendingCompletion > SlayerRecap.COMPLETION_CONFIRMATION_MILLIS) {
            pendingCompletion = null;
            pending.clear();
            return false;
        }
        for (var type : SlayerRecap.Type.values()) {
            if (!type.matchesXp(line)) continue;
            boss = type;
            completion = pendingCompletion;
            recordCompletion(boss, completion);
            pending.stream().filter(drop -> DROPS.get(type).contains(drop.name())).forEach(this::addFightDrop);
            pending.clear();
            pendingCompletion = null;
            return true;
        }
        return false;
    }

    public boolean watchingInventory(long now) {
        if (completion != null && now - completion > DROP_WINDOW_MILLIS) clearFight();
        lastCompletion.entrySet().removeIf(entry -> {
            if (now - entry.getValue() <= SACK_WINDOW_MILLIS) return false;
            COMMON_DROPS.get(entry.getKey()).forEach(sackTransfers::remove);
            return true;
        });
        boolean watching = boss != null || !lastCompletion.isEmpty();
        if (!watching) forgetInventory();
        return watching;
    }

    public static String commonDropName(String itemName) {
        return COMMON_NAMES.get(key(itemName));
    }

    // Only common drops use inventory and sacks, so chat, inventory and sacks cannot
    // all count the same announced drop.
    public boolean observeInventory(Map<String, Integer> snapshot, long now, boolean canCreditLoot) {
        if (!watchingInventory(now)) return false;
        var previous = inventory;
        inventory = Map.copyOf(snapshot);
        if (previous == null) return false;

        boolean changed = false;
        for (var entry : previous.entrySet()) {
            String name = entry.getKey();
            long decrease = entry.getValue() - snapshot.getOrDefault(name, 0);
            if (decrease <= 0) continue;
            var source = recentCompletion(name, now);
            if (source == null) continue;
            var transfer = sackTransfers.computeIfAbsent(name, ignored -> new SackTransfers());
            if (now - transfer.sackTime <= BEFORE_COMPLETION_MILLIS) {
                long duplicate = Math.min(decrease, transfer.sackAmount);
                transfer.sackAmount -= duplicate;
                if (duplicate > 0) {
                    totals.setProperty(key(name), Long.toString(Math.max(0, count(name) - duplicate)));
                    if (transfer.sackAmount == 0) {
                        if (transfer.sackAddedDropKill) {
                            String property = rateDropKillsKey(source, name);
                            totals.setProperty(property, Long.toString(readCount(property) - 1));
                        }
                        if (readCount(dropKillKey(name)) == transfer.sackDropKill) {
                            totals.setProperty(dropKillKey(name), Long.toString(transfer.previousDropKill));
                        }
                    }
                    changed = true;
                }
                decrease -= duplicate;
            }
            if (decrease > 0) {
                if (now - transfer.removalTime > SACK_WINDOW_MILLIS) transfer.inventoryRemoved = 0;
                transfer.inventoryRemoved += decrease;
                transfer.removalTime = now;
            }
        }
        if (!canCreditLoot || boss == null) return changed;
        for (String name : COMMON_DROPS.get(boss)) {
            int increase = snapshot.getOrDefault(name, 0) - previous.getOrDefault(name, 0);
            if (increase > 0) changed |= recordDrop(new PendingDrop(name, increase, now, false, false));
        }
        return changed;
    }

    public void forgetInventory() {
        inventory = null;
    }

    public boolean observeSackAdditions(String hover, long now) {
        if (!hover.startsWith("Added items:\n")) return false;
        boolean changed = false;
        for (String line : hover.split("\\R")) {
            var addition = SACK_ADDITION.matcher(line.strip());
            if (!addition.matches()) continue;
            String name = commonDropName(addition.group(2));
            if (name == null) continue;
            var source = recentCompletion(name, now);
            if (source == null) continue;
            long amount = Long.parseLong(addition.group(1).replace(",", ""));
            var transfer = sackTransfers.computeIfAbsent(name, ignored -> new SackTransfers());
            if (now - transfer.removalTime > SACK_WINDOW_MILLIS) transfer.inventoryRemoved = 0;
            long duplicate = Math.min(amount, transfer.inventoryRemoved);
            amount -= duplicate;
            transfer.inventoryRemoved -= duplicate;
            if (amount == 0) continue;
            long kill = readCount(killKey(source));
            if (transfer.sackAmount == 0 || transfer.sackDropKill != kill
                    || now - transfer.sackTime > BEFORE_COMPLETION_MILLIS) {
                transfer.sackAmount = 0;
                transfer.previousDropKill = readCount(dropKillKey(name));
                transfer.sackDropKill = kill;
                transfer.sackAddedDropKill = false;
            }
            transfer.sackAmount += amount;
            transfer.sackTime = now;
            transfer.sackAddedDropKill |= add(name, amount, source);
            changed = true;
        }
        return changed;
    }

    private SlayerRecap.Type recentCompletion(String name, long now) {
        for (var entry : lastCompletion.entrySet()) {
            if (now - entry.getValue() <= SACK_WINDOW_MILLIS && COMMON_DROPS.get(entry.getKey()).contains(name)) {
                return entry.getKey();
            }
        }
        return null;
    }

    private boolean recordDrop(PendingDrop drop) {
        if (completion == null) {
            if (pendingCompletion == null) discardStalePendingDrops(drop.time());
            pending.add(drop);
            return false;
        }
        addFightDrop(drop);
        return true;
    }

    private void discardStalePendingDrops(long now) {
        pending.removeIf(drop -> !drop.announcedDuringCocoon()
                && now - drop.time() > (boss == null && drop.highRarityAnnouncement()
                        ? ANNOUNCEMENT_GRACE_MILLIS : BEFORE_COMPLETION_MILLIS));
    }

    private void addFightDrop(PendingDrop drop) {
        if (drop.amount() > 1 && DROPS.get(boss).contains(drop.name())) {
            totals.setProperty(stackDropKey(drop.name()), "true");
        }
        add(drop.name(), drop.amount(), boss);
        var transfer = sackTransfers.get(drop.name());
        if (transfer != null && transfer.sackDropKill == readCount(killKey(boss))) {
            transfer.previousDropKill = transfer.sackDropKill;
            transfer.sackAddedDropKill = false;
        }
    }

    private boolean add(String name, long amount, SlayerRecap.Type type) {
        long total = count(name);
        totals.setProperty(key(name), Long.toString(total + Math.min(amount, Long.MAX_VALUE - total)));
        long kill = readCount(killKey(type));
        String bossProperty = "dropBoss." + key(name);
        boolean firstDropOnKill = kill > readCount(rateStartKey(type))
                && (kill != readCount(dropKillKey(name)) || !type.command().equals(totals.getProperty(bossProperty)));
        if (firstDropOnKill) {
            String property = rateDropKillsKey(type, name);
            totals.setProperty(property, Long.toString(readCount(property) + 1));
        }
        totals.setProperty(dropKillKey(name), Long.toString(kill));
        totals.setProperty(bossProperty, type.command());
        return firstDropOnKill;
    }

    public void resetQuest() {
        clearFight();
        awaitingSpawn = false;
        pendingCompletion = null;
        lastCompletion.clear();
        sackTransfers.clear();
        forgetInventory();
    }

    private void clearFight() {
        boss = null;
        bossTier = 0;
        completion = null;
        cocooned = false;
        pending.clear();
    }

    private long count(String name) {
        return readCount(key(name));
    }

    private long readCount(String property) {
        try {
            return Math.max(0, Long.parseLong(totals.getProperty(property, "0")));
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private static String killKey(SlayerRecap.Type type) {
        return "bossKills." + type.command();
    }

    private static String dropKillKey(String name) {
        return "dropKill." + key(name);
    }

    private static String rateStartKey(SlayerRecap.Type type) {
        return "rateStart." + type.command();
    }

    private static String rateRecapExtraKey(SlayerRecap.Type type) {
        return "rateRecapExtra." + type.command();
    }

    private static String rateHistoricalDropsKey(String name) {
        return "rateHistoricalDrops." + key(name);
    }

    private static String manualDropsKey(String name) {
        return "manualDrops." + key(name);
    }

    private static String manualStackSizeKey(String name) {
        return "manualStackSize." + key(name);
    }

    private static String stackDropKey(String name) {
        return "stackDrop." + key(name);
    }

    private static String manualBossesKey(SlayerRecap.Type type) {
        return "manualBosses." + type.command();
    }

    private static String rateDropKillsKey(SlayerRecap.Type type, String name) {
        return "rateDropKills." + type.command() + "." + key(name);
    }

    private static String key(String name) {
        return KEY_SEPARATORS.matcher(name.toLowerCase(Locale.ROOT)).replaceAll("");
    }

    public void save() throws IOException {
        for (var type : SlayerRecap.Type.values()) {
            totals.putIfAbsent(rateStartKey(type), "0");
        }
        var directory = file.toAbsolutePath().getParent();
        Files.createDirectories(directory);
        var temporary = Files.createTempFile(directory, "vellum-slayer-drops-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(temporary)) {
                totals.store(writer, "Vellum Slayer drops");
            }
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
