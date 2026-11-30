package dev.skyblockcompanion.skyblockitems;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipInputStream;

public record SkyBlockCatalog(Map<String, Item> items, Map<String, List<String>> families, List<Recipe> recipes,
                              Map<String, String> itemOverlays) {
    public record Item(String id, String material, int damage, String name, List<String> lore, String nbt) {}
    private record ItemOverlay(int version, String nbt) {}
    public record Ingredient(String id, int count) {
        public static final Ingredient EMPTY = new Ingredient("", 0);
    }
    public enum Kind { CRAFTING, FORGE, SHOP, DROP }

    public record Recipe(Kind kind, List<Ingredient> ingredients, Ingredient output,
                         int durationSeconds, String requirement) {
        public boolean forge() { return kind == Kind.FORGE; }
    }

    public static SkyBlockCatalog read(InputStream source, int dataVersion) throws IOException {
        Map<String, Item> items = new LinkedHashMap<>();
        Map<String, List<String>> families = new LinkedHashMap<>();
        List<Recipe> recipes = new ArrayList<>();
        Map<String, ItemOverlay> overlays = new LinkedHashMap<>();
        try (var zip = new ZipInputStream(source)) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                String path = entry.getName();
                if (entry.isDirectory()) {
                    continue;
                }
                if (path.endsWith("/parents.json") || path.equals("parents.json")) {
                    json(zip).asMap().forEach((parent, children) -> {
                        if (children.isJsonArray()) {
                            families.put(parent, children.getAsJsonArray().asList().stream()
                                    .filter(JsonElement::isJsonPrimitive).map(JsonElement::getAsString).toList());
                        }
                    });
                } else if (path.endsWith(".json") && (path.startsWith("items/") || path.contains("/items/"))) {
                    readItem(json(zip), items, recipes);
                } else if (path.endsWith(".snbt")) {
                    readOverlay(zip, path, dataVersion, overlays);
                }
            }
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid SkyBlock catalog", invalid);
        }
        if (items.isEmpty() || families.isEmpty() || recipes.isEmpty()) {
            throw new IOException("SkyBlock catalog is missing items, families, or recipes");
        }
        Map<String, String> itemOverlays = new LinkedHashMap<>();
        overlays.forEach((id, overlay) -> itemOverlays.put(id, overlay.nbt()));
        return new SkyBlockCatalog(Collections.unmodifiableMap(items), Collections.unmodifiableMap(families),
                recipes.stream().distinct().toList(), Collections.unmodifiableMap(itemOverlays));
    }

    private static void readOverlay(ZipInputStream zip, String path, int dataVersion,
                                    Map<String, ItemOverlay> overlays) throws IOException {
        String relative = path.contains("/itemsOverlay/") ? path.substring(path.indexOf("/itemsOverlay/") + 1) : path;
        String[] parts = relative.split("/");
        if (parts.length != 3 || !parts[0].equals("itemsOverlay")) {
            return;
        }
        int version;
        try {
            version = Integer.parseInt(parts[1]);
        } catch (NumberFormatException ignored) {
            return;
        }
        String id = parts[2].substring(0, parts[2].length() - ".snbt".length());
        ItemOverlay previous = overlays.get(id);
        if (version <= dataVersion && (previous == null || version > previous.version())) {
            overlays.put(id, new ItemOverlay(version, new String(zip.readAllBytes(), StandardCharsets.UTF_8)));
        }
    }

    private static JsonObject json(ZipInputStream zip) {
        return JsonParser.parseReader(new InputStreamReader(zip, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static void readItem(JsonObject json, Map<String, Item> items, List<Recipe> recipes) {
        String id = string(json, "internalname", "");
        if (id.isBlank()) {
            return;
        }
        List<String> lore = json.has("lore") && json.get("lore").isJsonArray()
                ? json.getAsJsonArray("lore").asList().stream().filter(JsonElement::isJsonPrimitive)
                        .map(JsonElement::getAsString).toList()
                : List.of();
        items.put(id, new Item(id, string(json, "itemid", "minecraft:paper"), number(json, "damage", 0),
                string(json, "displayname", id), lore, string(json, "nbttag", "")));
        String requirement = string(json, "crafttext", "");
        if (json.has("recipe") && json.get("recipe").isJsonObject()) {
            addRecipe(json.getAsJsonObject("recipe"), id, requirement, false, recipes);
        }
        if (json.has("recipes") && json.get("recipes").isJsonArray()) {
            for (JsonElement value : json.getAsJsonArray("recipes")) {
                if (!value.isJsonObject()) {
                    continue;
                }
                JsonObject recipe = value.getAsJsonObject();
                switch (string(recipe, "type", "")) {
                    case "crafting" -> addRecipe(recipe, id, requirement, false, recipes);
                    case "forge" -> addRecipe(recipe, id, requirement, true, recipes);
                    case "npc_shop" -> addShop(recipe, id, recipes);
                    case "drops" -> addDrops(recipe, id, recipes);
                    default -> { }
                }
            }
        }
    }

    private static void addShop(JsonObject json, String merchant, List<Recipe> recipes) {
        var result = ingredient(string(json, "result", ""));
        if (result.count() == 0 || !(json.get("cost") instanceof com.google.gson.JsonArray costs)) return;
        List<Ingredient> inputs = new ArrayList<>();
        inputs.add(new Ingredient(merchant, 1));
        for (var cost : costs) {
            if (!cost.isJsonPrimitive()) return;
            var price = ingredient(cost.getAsString());
            if (price.count() == 0) return;
            inputs.add(price);
        }
        recipes.add(new Recipe(Kind.SHOP, List.copyOf(inputs), result, 0, ""));
    }

    private static void addDrops(JsonObject json, String mob, List<Recipe> recipes) {
        if (!(json.get("drops") instanceof com.google.gson.JsonArray drops)) return;
        for (var drop : drops) {
            var record = drop.isJsonObject() ? drop.getAsJsonObject() : new JsonObject();
            var output = ingredient(drop.isJsonPrimitive() ? drop.getAsString() : string(record, "id", ""));
            if (output.count() == 0) continue;
            List<String> details = new ArrayList<>();
            String chance = string(record, "chance", "");
            if (!chance.isBlank()) details.add("Drop chance: " + chance);
            if (record.get("extra") instanceof com.google.gson.JsonArray extra) {
                for (var line : extra) if (line.isJsonPrimitive()) details.add(line.getAsString());
            }
            recipes.add(new Recipe(Kind.DROP, List.of(new Ingredient(mob, 1)), output, 0, String.join("\n", details)));
        }
    }

    private static void addRecipe(JsonObject json, String id, String requirement, boolean forge, List<Recipe> recipes) {
        List<Ingredient> ingredients = new ArrayList<>();
        if (forge) {
            if (!json.has("inputs") || !json.get("inputs").isJsonArray()) {
                return;
            }
            for (JsonElement value : json.getAsJsonArray("inputs")) {
                if (!value.isJsonPrimitive()) {
                    return;
                }
                ingredients.add(ingredient(value.getAsString()));
            }
        } else {
            for (char row = 'A'; row <= 'C'; row++) {
                for (int col = 1; col <= 3; col++) {
                    ingredients.add(ingredient(string(json, row + Integer.toString(col), "")));
                }
            }
        }
        int count = number(json, "count", 1);
        String output = string(json, "overrideOutputId", id);
        if (count > 0 && !output.isBlank() && ingredients.stream().anyMatch(input -> input.count() > 0)) {
            recipes.add(new Recipe(forge ? Kind.FORGE : Kind.CRAFTING, List.copyOf(ingredients), new Ingredient(output, count),
                    number(json, "duration", 0), requirement));
        }
    }

    private static Ingredient ingredient(String value) {
        if (value.isBlank()) {
            return Ingredient.EMPTY;
        }
        int separator = value.lastIndexOf(':');
        if (separator > 0) {
            try {
                int count = new java.math.BigDecimal(value.substring(separator + 1)).intValueExact();
                return count > 0 ? new Ingredient(value.substring(0, separator), count) : Ingredient.EMPTY;
            } catch (ArithmeticException ignored) {
                return Ingredient.EMPTY;
            } catch (NumberFormatException ignored) {
                // A namespaced ID can contain a colon without a count.
            }
        }
        return new Ingredient(value, 1);
    }

    private static String string(JsonObject json, String name, String fallback) {
        JsonElement value = json.get(name);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : fallback;
    }

    private static int number(JsonObject json, String name, int fallback) {
        try {
            return Integer.parseInt(string(json, name, ""));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
