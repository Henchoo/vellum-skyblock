package dev.vellum.skyblockitems;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

final class EnchantmentSources {
    private static final Pattern ITEM_ID = Pattern.compile("[^;]+;(\\d{1,3})");
    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-or]");
    private static final Pattern SOURCE_TIERS = Pattern.compile("\\(([IVX]+)(?:\\s*[-–—]\\s*([IVX]+))?\\)$");
    private static final List<String> ROMAN_TIERS = List.of("", "I", "II", "III", "IV", "V", "VI",
            "VII", "VIII", "IX", "X");

    private EnchantmentSources() {}

    static List<String> forBook(String material, String id, List<String> lore) {
        if (!material.equals("minecraft:enchanted_book")) return lore;
        var book = ITEM_ID.matcher(id);
        if (!book.matches()) return lore;
        int tier = Integer.parseInt(book.group(1));

        for (int header = 0; header < lore.size(); header++) {
            if (!plain(lore.get(header)).equals("Sources:")) continue;
            var filtered = new ArrayList<>(lore.subList(0, header + 1));
            int row = header + 1;
            while (row < lore.size() && plain(lore.get(row)).startsWith("- ")) {
                String line = lore.get(row++);
                if (appliesToTier(plain(line), tier)) filtered.add(line);
            }
            if (row == header + 1) return lore;
            if (filtered.size() == header + 1) {
                filtered.removeLast();
                if (row < lore.size() && plain(lore.get(row)).isEmpty()
                        && (header == 0 || plain(lore.get(header - 1)).isEmpty())) row++;
            }
            filtered.addAll(lore.subList(row, lore.size()));
            return List.copyOf(filtered);
        }
        return lore;
    }

    private static boolean appliesToTier(String line, int tier) {
        var levels = SOURCE_TIERS.matcher(line);
        if (!levels.find()) return true;
        int first = ROMAN_TIERS.indexOf(levels.group(1));
        int last = levels.group(2) == null ? first : ROMAN_TIERS.indexOf(levels.group(2));
        return first < 0 || last < first || (tier >= first && tier <= last);
    }

    private static String plain(String line) {
        return FORMATTING.matcher(line).replaceAll("").strip();
    }
}
