package com.pride.powah;

import com.google.gson.*;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.JsonUtils;
import net.minecraftforge.oredict.OreDictionary;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/**
 * Energizing recipes: 1..6 ingredients on the orb + energy from rods -> result. Loaded from assets/powah/energizing/*.json
 * (converted from Powah) and from config/powah/energizing/*.json (pack makers; same format, same name overrides).
 */
public final class EnergizingRecipes {
    private EnergizingRecipes() {}

    public static final class Recipe {
        public final String id;
        public final List<List<ItemStack>> ingredients;
        public final ItemStack result;
        public final long energy;

        Recipe(String id, List<List<ItemStack>> ing, ItemStack result, long energy) {
            this.id = id;
            this.ingredients = ing;
            this.result = result;
            this.energy = energy;
        }

        public long scaledEnergy() {
            return Math.max(1, (long) (energy * PowahConfig.energizingRatio));
        }

        /** Powah EnergizingRecipe.matches: every non-empty input matches one ingredient, all ingredients used */
        public boolean matches(List<ItemStack> inputs) {
            List<List<ItemStack>> left = new ArrayList<>(ingredients);
            for (ItemStack in : inputs) {
                if (in.isEmpty()) continue;
                boolean found = false;
                for (Iterator<List<ItemStack>> it = left.iterator(); it.hasNext(); ) {
                    if (test(it.next(), in)) {
                        it.remove();
                        found = true;
                        break;
                    }
                }
                if (!found) return false;
            }
            return left.isEmpty();
        }
    }

    public static final Map<String, Recipe> RECIPES = new LinkedHashMap<>();

    static boolean test(List<ItemStack> options, ItemStack in) {
        for (ItemStack o : options) if (OreDictionary.itemMatches(o, in, false)) return true;
        return false;
    }

    public static Recipe find(List<ItemStack> inputs) {
        for (Recipe r : RECIPES.values()) if (r.matches(inputs)) return r;
        return null;
    }

    static List<ItemStack> ingredient(JsonObject o) {
        if (o.has("ore")) {
            List<ItemStack> l = new ArrayList<>();
            for (ItemStack s : OreDictionary.getOres(JsonUtils.getString(o, "ore"))) l.add(s);
            return l;
        }
        Item it = Item.getByNameOrId(JsonUtils.getString(o, "item"));
        if (it == null) return Collections.emptyList();
        return Collections.singletonList(new ItemStack(it, 1, JsonUtils.getInt(o, "data", 0)));
    }

    static void parse(String id, JsonObject o) {
        List<List<ItemStack>> ing = new ArrayList<>();
        for (JsonElement e : JsonUtils.getJsonArray(o, "ingredients")) {
            List<ItemStack> l = ingredient(e.getAsJsonObject());
            if (l.isEmpty()) {
                Powah.LOG.warn("Energizing recipe {} skipped: ingredient {} has no items", id, e);
                RECIPES.remove(id);
                return;
            }
            ing.add(l);
        }
        JsonObject r = JsonUtils.getJsonObject(o, "result");
        Item it = Item.getByNameOrId(JsonUtils.getString(r, "item"));
        if (it == null || ing.isEmpty() || ing.size() > 6) {
            Powah.LOG.warn("Energizing recipe {} skipped (bad result or ingredient count)", id);
            return;
        }
        RECIPES.put(id, new Recipe(id, ing, new ItemStack(it, JsonUtils.getInt(r, "count", 1), JsonUtils.getInt(r, "data", 0)),
                o.get("energy").getAsLong()));
    }

    public static void load(File configDir) {
        RECIPES.clear();
        Gson g = new Gson();
        try (InputStream idx = Powah.class.getResourceAsStream("/assets/powah/energizing/_index.txt")) {
            BufferedReader br = new BufferedReader(new InputStreamReader(idx, StandardCharsets.UTF_8));
            for (String line; (line = br.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty()) continue;
                try (InputStream in = Powah.class.getResourceAsStream("/assets/powah/energizing/" + line)) {
                    parse(line.replace(".json", ""), g.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class));
                }
            }
        } catch (Exception e) {
            Powah.LOG.error("Could not load built-in energizing recipes", e);
        }
        File dir = new File(configDir, "powah/energizing");
        if (!dir.isDirectory()) {
            dir.mkdirs();
            try {
                Files.write(new File(dir, "README.txt").toPath(), Arrays.asList(
                        "Put energizing recipes here (*.json), same format as the built-in ones, e.g.:",
                        "{\"ingredients\":[{\"item\":\"minecraft:diamond\"},{\"ore\":\"ingotGold\"}],\"energy\":100000,\"result\":{\"item\":\"minecraft:emerald\",\"count\":2}}",
                        "A file named like a built-in recipe (e.g. niotic_crystal.json) replaces it; {\"remove\":true} removes it."), StandardCharsets.UTF_8);
            } catch (IOException ignored) {}
        }
        File[] files = dir.listFiles((d, n) -> n.endsWith(".json"));
        if (files != null) for (File f : files) {
            try (Reader r = new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8)) {
                String id = f.getName().replace(".json", "");
                JsonObject o = g.fromJson(r, JsonObject.class);
                if (JsonUtils.getBoolean(o, "remove", false)) RECIPES.remove(id);
                else parse(id, o);
            } catch (Exception e) {
                Powah.LOG.error("Bad energizing recipe {}", f, e);
            }
        }
        Powah.LOG.info("Loaded {} energizing recipes", RECIPES.size());
    }
}
