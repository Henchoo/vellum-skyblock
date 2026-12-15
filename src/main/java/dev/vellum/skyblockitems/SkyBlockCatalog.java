package dev.vellum.skyblockitems;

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
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipInputStream;

public record SkyBlockCatalog(Map<String, Item> items, Map<String, List<String>> families, List<Recipe> recipes,
                              Map<String, String> itemOverlays) {
    public record Item(String id, String material, int damage, String name, List<String> lore, String nbt) {}
    private record ItemOverlay(int version, String nbt) {}
    public record Ingredient(String id, int count) {
        public static final Ingredient EMPTY = new Ingredient("", 0);
    }
    public enum Kind { CRAFTING, FORGE, SHOP, DROP, KAT }

    public record MobDrop(Ingredient item, String details) {}

    public record Recipe(Kind kind, List<Ingredient> ingredients, Ingredient output,
                         int durationSeconds, String requirement, String mobModel,
                         String mobName, int mobLevel, List<MobDrop> drops) {
        public Recipe(Kind kind, List<Ingredient> ingredients, Ingredient output,
                      int durationSeconds, String requirement) {
            this(kind, ingredients, output, durationSeconds, requirement, "", "", 0, List.of());
        }

        List<MobDrop> mobDrops() {
            return drops.isEmpty() ? List.of(new MobDrop(output, requirement)) : drops;
        }

        public boolean forge() { return kind == Kind.FORGE; }
    }

    public static SkyBlockCatalog read(InputStream source, int dataVersion) throws IOException {
        Map<String, Item> items = new LinkedHashMap<>();
        Map<String, List<String>> families = new LinkedHashMap<>();
        List<Recipe> recipes = new ArrayList<>();
        Map<String, ItemOverlay> overlays = new LinkedHashMap<>();
        Map<String, String> mobModels = new LinkedHashMap<>();
        JsonObject petNumbers = new JsonObject();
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
                } else if (path.equals("constants/petnums.json") || path.endsWith("/constants/petnums.json")) {
                    petNumbers = json(zip);
                } else if (path.matches("(?:[^/]+/)?mobs/[^/]+\\.json")) {
                    readMobModel(zip, path, mobModels);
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
        JsonObject numbers = petNumbers;
        items.replaceAll((id, item) -> petPreview(item, numbers));
        overlays.forEach((id, overlay) -> itemOverlays.put(id, overlay.nbt()));
        return new SkyBlockCatalog(Collections.unmodifiableMap(items), Collections.unmodifiableMap(families),
                recipes.stream().map(recipe -> resolveMobModel(recipe, mobModels)).distinct().toList(),
                Collections.unmodifiableMap(itemOverlays));
    }

    private static void readMobModel(ZipInputStream zip, String path, Map<String, String> models) throws IOException {
        try {
            var model = json(zip);
            String type = string(model, "entitytype", string(model, "entity", ""));
            String key = "@neurepo:mobs/" + path.substring(path.lastIndexOf('/') + 1, path.length() - 5);
            models.put(key, type);
        } catch (RuntimeException ignored) {
            // A malformed optional preview should not prevent the item catalog from loading.
        }
    }

    private static Recipe resolveMobModel(Recipe recipe, Map<String, String> models) {
        if (recipe.kind() != Kind.DROP || recipe.mobModel().isBlank()) return recipe;
        String model = recipe.mobModel();
        if (model.startsWith("@neurepo:")) {
            model = models.getOrDefault(model.replaceFirst("\\.json$", ""), "");
        }
        if (model.startsWith("@")) model = model.substring(1);
        model = switch (model) {
            case "Eisengolem" -> "iron_golem";
            case "Snowman" -> "snow_golem";
            case "Pigman" -> "zombified_piglin";
            case "Dragon" -> "ender_dragon";
            default -> model.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
        };
        return new Recipe(recipe.kind(), recipe.ingredients(), recipe.output(), recipe.durationSeconds(),
                recipe.requirement(), model, recipe.mobName(), recipe.mobLevel(), recipe.drops());
    }

    private static final List<String> PET_RARITIES = List.of(
            "COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC", "DIVINE", "SPECIAL", "VERY_SPECIAL");

    static java.util.Optional<String> petItemId(String petInfo) {
        try {
            var pet = JsonParser.parseString(petInfo);
            if (pet instanceof JsonObject data) {
                String type = string(data, "type", "");
                int rarity = PET_RARITIES.indexOf(string(data, "tier", ""));
                if (!type.isBlank() && rarity >= 0) return java.util.Optional.of(type + ";" + rarity);
            }
        } catch (com.google.gson.JsonParseException ignored) {
            // Keep the generic item ID for invalid pet data.
        }
        return java.util.Optional.empty();
    }

    private static Item petPreview(Item item, JsonObject numbers) {
        if (!item.name().contains("{LVL}")) {
            return item;
        }
        String[] id = item.id().split(";", -1);
        if (id.length != 2 || id[1].length() != 1) {
            return item;
        }
        int rarity = id[1].charAt(0) - '0';
        if (rarity < 0 || rarity >= PET_RARITIES.size()) {
            return item;
        }
        JsonElement level = numbers;
        for (String key : List.of(id[0], PET_RARITIES.get(rarity))) {
            if (level == null || !level.isJsonObject()) {
                return item;
            }
            level = level.getAsJsonObject().get(key);
        }
        if (level == null || !level.isJsonObject()) {
            return item;
        }
        var start = petNumbersAtLevel(level.getAsJsonObject().get("1"));
        var values = petNumbersAtLevel(level.getAsJsonObject().get("100"));
        if (values.isEmpty()) {
            return item;
        }
        values.replaceAll((key, end) -> {
            String first = start.getOrDefault(key, end);
            return first.equals(end) ? end : first + " → " + end;
        });
        String levelRange = "1 → 100";
        values.put("{LVL}", levelRange);
        var lore = item.lore().stream().map(line -> {
            for (var entry : values.entrySet()) {
                line = line.replace(entry.getKey(), entry.getValue());
            }
            return line;
        }).toList();
        return new Item(item.id(), item.material(), item.damage(), item.name().replace("{LVL}", levelRange), lore, item.nbt());
    }

    private static Map<String, String> petNumbersAtLevel(JsonElement level) {
        var values = new LinkedHashMap<String, String>();
        if (level == null || !level.isJsonObject()) {
            return values;
        }
        var stats = level.getAsJsonObject().get("statNums");
        if (stats != null && stats.isJsonObject()) {
            stats.getAsJsonObject().asMap().forEach((key, value) -> addPetNumber(values, key, value));
        }
        var abilities = level.getAsJsonObject().get("otherNums");
        if (abilities != null && abilities.isJsonArray()) {
            var array = abilities.getAsJsonArray();
            for (int i = 0; i < array.size(); i++) {
                addPetNumber(values, Integer.toString(i), array.get(i));
            }
        }
        return values;
    }

    private static void addPetNumber(Map<String, String> values, String key, JsonElement value) {
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
            values.put("{" + key + "}", value.getAsBigDecimal().stripTrailingZeros().toPlainString());
        }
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
        String material = string(json, "itemid", "minecraft:paper");
        items.put(id, new Item(id, material, number(json, "damage", 0),
                string(json, "displayname", id), EnchantmentSources.forBook(material, id, lore),
                string(json, "nbttag", "")));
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
                    case "katgrade" -> addKatUpgrade(recipe, recipes);
                    default -> { }
                }
            }
        }
    }

    private static void addKatUpgrade(JsonObject json, List<Recipe> recipes) {
        var input = ingredient(string(json, "input", ""));
        var output = ingredient(string(json, "output", ""));
        int seconds = number(json, "time", -1);
        int coins = number(json, "coins", -1);
        if (input.count() != 1 || output.count() != 1 || input.id().equals(output.id())
                || seconds < 0 || coins < 0 || !(json.get("items") instanceof com.google.gson.JsonArray materials)) {
            return;
        }

        List<Ingredient> inputs = new ArrayList<>();
        inputs.add(input);
        for (var material : materials) {
            if (!material.isJsonPrimitive()) return;
            var cost = ingredient(material.getAsString());
            if (cost.count() == 0) return;
            inputs.add(cost);
        }
        if (coins > 0) inputs.add(new Ingredient("SKYBLOCK_COIN", coins));
        recipes.add(new Recipe(Kind.KAT, List.copyOf(inputs), output, seconds, ""));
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
        List<MobDrop> loot = new ArrayList<>();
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
            loot.add(new MobDrop(output, String.join("\n", details)));
        }
        if (!loot.isEmpty()) {
            recipes.add(new Recipe(Kind.DROP, List.of(new Ingredient(mob, 1)), loot.getFirst().item(), 0,
                    "", string(json, "render", ""), string(json, "name", ""), number(json, "level", 0),
                    List.copyOf(loot)));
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
