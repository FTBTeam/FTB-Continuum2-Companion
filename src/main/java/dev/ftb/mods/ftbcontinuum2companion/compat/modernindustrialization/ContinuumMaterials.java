package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import aztech.modern_industrialization.compat.kubejs.material.MaterialBuilderJSWrapper;
import aztech.modern_industrialization.materials.MaterialBuilder;
import aztech.modern_industrialization.materials.MaterialRegistry;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.ftb.mods.ftbcontinuum2companion.JsonConfigLoader;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ContinuumMaterials {
    public static final Logger LOGGER = LoggerFactory.getLogger(ContinuumMaterials.class);
    public static final String FILE = "continuum2-mi-materials.json";

    private static final Map<String, JsonObject> MODIFY = new LinkedHashMap<>();
    private static JsonObject table;

    private ContinuumMaterials() {}

    public static void addMaterials() {
        JsonArray materials = table().getAsJsonArray("materials");
        if (materials == null) {
            return;
        }
        int count = 0;
        for (JsonElement element : materials) {
            JsonObject mat = element.getAsJsonObject();
            try {
                MaterialRegistry.addMaterial(build(mat));
                count++;
            } catch (RuntimeException e) {
                LOGGER.error("Could not register MI material {} from {}", mat.get("name"), FILE, e);
            }
        }
        LOGGER.info("Registered {} MI materials from {}", count, FILE);
    }

    public static void modify(MaterialBuilder builder) {
        JsonObject mod = modifications().get(builder.getMaterialName());
        if (mod == null) {
            return;
        }
        try {
            applyModification(builder, mod);
        } catch (RuntimeException e) {
            LOGGER.error("Could not modify MI material {} from {}", builder.getMaterialName(), FILE, e);
        }
    }

    private static void applyModification(MaterialBuilder builder, JsonObject mod) {
        MaterialBuilderJSWrapper wrapper = new MaterialBuilderJSWrapper(builder);
        if (mod.has("main_part")) {
            wrapper.setMainPart(mod.get("main_part").getAsString());
        }
        if (mod.has("ore_set")) {
            boolean dropsXp = !mod.has("drops_xp") || mod.get("drops_xp").getAsBoolean();
            wrapper.ore(oreJson(mod.get("ore_set").getAsString(), dropsXp));
        }
        if (mod.has("parts")) {
            wrapper.addParts(strings(mod.getAsJsonArray("parts")));
        }
        if (mod.has("raw_metal")) {
            wrapper.rawMetal(mod.get("raw_metal").getAsString());
        }
    }

    private static MaterialBuilder build(JsonObject mat) {
        String name = mat.get("name").getAsString();
        String english = mat.get("english").getAsString();
        String kind = mat.has("kind") ? mat.get("kind").getAsString() : "mineral";
        int color = Integer.decode(mat.get("color").getAsString());
        MaterialBuilder builder = new MaterialBuilder(english, name);
        MaterialBuilderJSWrapper wrapper = new MaterialBuilderJSWrapper(builder);
        builder.set(aztech.modern_industrialization.materials.property.MaterialProperty.MEAN_RGB, color);
        wrapper.materialSet(mat.has("set") ? mat.get("set").getAsString() : "dull");
        if (mat.has("hardness")) {
            wrapper.hardness(mat.get("hardness").getAsString());
        }
        wrapper.setMainPart(
                switch (kind) {
                    case "gem" -> "gem";
                    case "metal" -> "ingot";
                    default -> "dust";
                });
        String[] parts = mat.has("parts") ? strings(mat.getAsJsonArray("parts")) : defaultParts(kind);
        if (mat.has("ore_set")) {
            parts = with(parts, "crushed_dust");
        }
        if (mat.has("external_ingot")) {
            parts = without(parts, "ingot");
            String tag = mat.has("external_ingot_tag")
                    ? mat.get("external_ingot_tag").getAsString()
                    : "#c:ingots/" + name;
            wrapper.addExternalPart("ingot", mat.get("external_ingot").getAsString(), tag);
        }
        if (mat.has("external_parts")) {
            for (Map.Entry<String, JsonElement> entry :
                    mat.getAsJsonObject("external_parts").entrySet()) {
                parts = without(parts, entry.getKey());
                wrapper.addExternalPart(entry.getKey(), entry.getValue().getAsString());
            }
        }
        if (mat.has("ore_set")) {
            wrapper.ore(oreJson(mat.get("ore_set").getAsString(), !kind.equals("metal")));
        }
        if (parts.length > 0) {
            wrapper.addParts(parts);
        }
        if (mat.has("block")) {
            wrapper.block(mat.get("block").getAsString());
        }
        if (mat.has("cable")) {
            wrapper.cable(mat.get("cable").getAsString());
        }
        if (mat.has("machine_casing") && mat.get("machine_casing").getAsBoolean()) {
            wrapper.machineCasing();
        }
        if (kind.equals("metal") && !mat.has("external_ingot")) {
            wrapper.rawMetal(mat.has("raw_set") ? mat.get("raw_set").getAsString() : "iron");
        }
        wrapper.defaultRecipes();
        return builder;
    }

    private static JsonObject oreJson(String oreSet, boolean dropsXp) {
        JsonObject ore = new JsonObject();
        ore.addProperty("ore_set", oreSet);
        ore.addProperty("generate", false);
        if (dropsXp) {
            ore.addProperty("min_xp", 0);
            ore.addProperty("max_xp", 2);
        }
        return ore;
    }

    private static String[] defaultParts(String kind) {
        return switch (kind) {
            case "gem" -> new String[] {"gem", "dust", "tiny_dust"};
            case "metal" -> new String[] {"ingot", "nugget", "dust", "tiny_dust", "plate"};
            default -> new String[] {"dust", "tiny_dust"};
        };
    }

    private static String[] with(String[] parts, String extra) {
        for (String part : parts) {
            if (part.equals(extra)) {
                return parts;
            }
        }
        String[] out = Arrays.copyOf(parts, parts.length + 1);
        out[parts.length] = extra;
        return out;
    }

    private static String[] without(String[] parts, String drop) {
        return java.util.Arrays.stream(parts).filter(p -> !p.equals(drop)).toArray(String[]::new);
    }

    private static String[] strings(JsonArray array) {
        String[] out = new String[array.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = array.get(i).getAsString();
        }
        return out;
    }

    private static Map<String, JsonObject> modifications() {
        table();
        return MODIFY;
    }

    private static JsonObject table() {
        if (table == null) {
            JsonObject defaults = new JsonObject();
            defaults.add("modify", new JsonObject());
            defaults.add("materials", new JsonArray());
            JsonObject loaded =
                    JsonConfigLoader.loadOrCreate(LOGGER, "[mi materials]", FILE, () -> defaults, JsonObject.class);
            table = loaded != null ? loaded : defaults;
            JsonObject modify = table.getAsJsonObject("modify");
            if (modify != null) {
                for (Map.Entry<String, JsonElement> entry : modify.entrySet()) {
                    MODIFY.put(entry.getKey(), entry.getValue().getAsJsonObject());
                }
            }
        }
        return table;
    }
}
