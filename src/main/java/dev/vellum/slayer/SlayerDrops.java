package dev.vellum.slayer;

import dev.vellum.chattabs.ChatChannel;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;

public final class SlayerDrops {
    // Live boss loot tables: https://hypixelskyblock.minecraft.wiki/w/Slayer
    // Base chance below 5% on the tiers that drop the item.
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
                    "Sangria Dye",
                    "McGrubber's Burger",
                    "Unfanged Vampire Part",
                    "The One"));
    private static final long DROP_WINDOW_MILLIS = 5_000;
    private static final long BEFORE_COMPLETION_MILLIS = 1_000;
    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-or]");
    private static final Pattern KEY_SEPARATORS = Pattern.compile("[^a-z0-9]+");
    private static final Pattern ANNOUNCEMENT = Pattern.compile(
            "(?:(?:VERY|CRAZY|INSANE) )?RARE DROP!\\s+(.+?)(?:\\s+\\([+\\d][^()]*Magic Find\\))?");
    private static final Pattern BOOK = Pattern.compile(
            "(?:Enchanted Book(?: Bundle)?\\s*\\((.+)\\)|Enchanted Book(?: Bundle)?: (.+))");
    private static final Pattern QUANTITY = Pattern.compile("([1-9][0-9]{0,5})x\\s+(.+)");
    private static final Map<String, String> NAMES = new HashMap<>();
    private static final Map<String, String> REQUEST_ALIASES;

    static {
        DROPS.values().forEach(names -> names.forEach(name -> NAMES.put(key(name), name)));
        NAMES.put("core", "Judgement Core");
        NAMES.put("judgmentcore", "Judgement Core");
        NAMES.put("warden", "Warden Heart");
        NAMES.put("overflux", "Overflux Capacitor");
        NAMES.put("duplex", "Duplex I");
        NAMES.put("theoneiv", "The One");
        NAMES.put("grizzlybait", "Grizzly Salmon");
        NAMES.put("shardoftheshredded", "Shredded Sinew");
        NAMES.put("enderartifactupgrader", "Exceedingly Rare Ender Artifact Upgrade");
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
    private SlayerRecap.Type boss;
    private Long completion;

    private record PendingDrop(String name, long amount, long time) {}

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
    }

    public String partyReply(String message) {
        String request = ChatChannel.partyMessage(message).strip();
        if (!request.startsWith("!")) return null;
        String name = REQUEST_ALIASES.get(key(request.substring(1)));
        return name == null ? null : "[Vellum] " + name + ": " + count(name);
    }

    public boolean observeChat(String message, long now) {
        String line = FORMATTING.matcher(message).replaceAll("").strip();
        if (line.startsWith("SLAYER BOSS! The ") && line.endsWith(" spawned!")) {
            resetQuest();
            for (var type : SlayerRecap.Type.values()) {
                if (type.spawnTier(line) >= 0) {
                    boss = type;
                    break;
                }
            }
        } else if (line.equals("SLAYER QUEST FAILED!")) {
            resetQuest();
        } else if (line.equals("SLAYER QUEST COMPLETE!") && boss != null && completion == null) {
            completion = now;
            pending.removeIf(drop -> now - drop.time() > BEFORE_COMPLETION_MILLIS);
            boolean recorded = !pending.isEmpty();
            pending.forEach(drop -> add(drop.name(), drop.amount()));
            pending.clear();
            return recorded;
        }
        if (completion != null && now - completion > DROP_WINDOW_MILLIS) resetQuest();
        if (boss == null) return false;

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
        if (name == null || !DROPS.get(boss).contains(name)) return false;
        if (completion == null) {
            pending.removeIf(drop -> now - drop.time() > BEFORE_COMPLETION_MILLIS);
            pending.add(new PendingDrop(name, amount, now));
            return false;
        }
        add(name, amount);
        return true;
    }

    private void add(String name, long amount) {
        long total = count(name);
        totals.setProperty(key(name), Long.toString(total + Math.min(amount, Long.MAX_VALUE - total)));
    }

    public void resetQuest() {
        boss = null;
        completion = null;
        pending.clear();
    }

    private long count(String name) {
        try {
            return Math.max(0, Long.parseLong(totals.getProperty(key(name), "0")));
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private static String key(String name) {
        return KEY_SEPARATORS.matcher(name.toLowerCase(Locale.ROOT)).replaceAll("");
    }

    public void save() throws IOException {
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
