package com.chern.qualitylite.rpo;

import com.google.common.collect.ImmutableList;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.chern.qualitylite.QualityLite;
import com.chern.qualitylite.mixin.client.PackAccessor;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.util.GsonHelper;
import net.neoforged.fml.loading.FMLPaths;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * Overrides for the resource pack screen (idea of Resource Pack Overrides, written anew): config/resourcepackoverrides.json, same format as the original.
 * Titles, descriptions, order, hidden packs, packs that are on by default.
 */
public final class PackOverrides {
    private static final String FILE_NAME = "resourcepackoverrides.json";
    private static final String SCHEMA_VERSION = "2";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** What one entry of the file changes. A null field leaves the pack as it is. */
    public record Override(Component title, Component description, Pack.Position defaultPosition, PackCompatibility compatibility,
                           Boolean fixedPosition, Boolean required, Boolean hidden) {
        public static final Override EMPTY = new Override(null, null, null, null, null, null, null);

        public void apply(Pack pack) {
            PackAccessor acc = (PackAccessor) pack;
            if (title != null) {
                var location = pack.location();
                acc.ql$setLocation(new net.minecraft.server.packs.PackLocationInfo(location.id(), title, location.source(), location.knownPackInfo()));
            }
            if (required != null || fixedPosition != null || defaultPosition != null) {
                var config = pack.selectionConfig();
                acc.ql$setSelectionConfig(new net.minecraft.server.packs.PackSelectionConfig(required != null ? required : config.required(),
                        defaultPosition != null ? defaultPosition : config.defaultPosition(), fixedPosition != null ? fixedPosition : config.fixedPosition()));
            }
            if (description != null || compatibility != null || hidden != null) {
                acc.ql$setMetadata(new Pack.Metadata(description != null ? description : pack.getDescription(),
                        compatibility != null ? compatibility : pack.getCompatibility(), pack.getRequestedFeatures(),
                        acc.ql$metadata().overlays(), hidden != null ? hidden : pack.isHidden()));
            }
        }
    }

    private static Map<String, Override> overridesById = new HashMap<>();
    private static List<String> defaultResourcePacks;
    private static Override defaultOverride;
    private static int failedReloads;
    public static boolean debugTooltips;

    public static void applyPackOverride(Pack pack) {
        getOverride(pack.getId()).apply(pack);
    }

    public static Override getOverride(String id) {
        if (defaultOverride == null) load();
        return overridesById.getOrDefault(id, defaultOverride);
    }

    /** The packs that are on when there is no options.txt. After a failed reload (the argument is true) they are handed out a limited number of times. */
    public static List<String> getDefaultResourcePacks(boolean afterFailure) {
        if (defaultResourcePacks == null) load();
        if (afterFailure && --failedReloads < 0) return ImmutableList.of();
        return defaultResourcePacks;
    }

    public static File file() {
        return FMLPaths.CONFIGDIR.get().resolve(FILE_NAME).toFile();
    }

    public static void load() {
        defaultResourcePacks = ImmutableList.of();
        defaultOverride = Override.EMPTY;
        failedReloads = 5;
        File file = file();
        try {
            if (!file.exists()) {
                File parent = file.getParentFile();
                if (!parent.exists()) parent.mkdirs();
                JsonObject empty = new JsonObject();
                empty.addProperty("schema_version", SCHEMA_VERSION);
                try (Writer writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
                    GSON.toJson(empty, writer);
                }
            }
            try (BufferedReader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
                deserialize(GSON.fromJson(reader, JsonElement.class));
            }
        } catch (IOException | RuntimeException e) {
            QualityLite.LOGGER.error("Failed to read {} in config directory: {}", FILE_NAME, e.toString());
        }
    }

    private static void deserialize(JsonElement root) {
        JsonObject json = GsonHelper.convertToJsonObject(root, "resource pack override");
        String schema = GsonHelper.getAsString(json, "schema_version", "1");
        if (!schema.equals(SCHEMA_VERSION)) {
            QualityLite.LOGGER.warn("Outdated config schema! Config might not work correctly. Current schema is {}.", SCHEMA_VERSION);
        }
        failedReloads = GsonHelper.getAsInt(json, "failed_reloads_per_session", 5);
        if (json.has("default_packs")) {
            ImmutableList.Builder<String> builder = ImmutableList.builder();
            for (JsonElement element : json.getAsJsonArray("default_packs")) builder.add(element.getAsString());
            defaultResourcePacks = builder.build();
        }
        if (json.has("default_overrides")) defaultOverride = deserializeEntry(json.get("default_overrides"));
        if (!json.has("pack_overrides")) return;
        Map<String, Override> entries = new HashMap<>();
        Map<String, List<String>> groups = new HashMap<>();
        for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("pack_overrides").entrySet()) {
            JsonElement value = entry.getValue();
            if (value.isJsonObject()) {
                entries.put(entry.getKey(), deserializeEntry(value));
            } else if (value.isJsonArray()) {
                JsonArray array = GsonHelper.convertToJsonArray(value, entry.getKey());
                List<String> members = groups.computeIfAbsent(entry.getKey(), k -> new ArrayList<>());
                for (JsonElement element : array) members.add(element.getAsString());
            }
        }
        // in the first version of the schema a group was named with one dollar, in the second with two
        String prefix = schema.equals("1") ? "$" : "$$";
        Map<String, Override> result = new HashMap<>();
        for (Map.Entry<String, Override> entry : entries.entrySet()) {
            String key = entry.getKey();
            if (key.startsWith(prefix)) {
                List<String> members = groups.get(key.substring(prefix.length()));
                if (members == null) throw new IllegalArgumentException("Unknown group id %s".formatted(key));
                for (String member : members) result.put(member, entry.getValue());
            } else {
                result.put(key, entry.getValue());
            }
        }
        overridesById = result;
    }

    private static Override deserializeEntry(JsonElement element) {
        JsonObject json = GsonHelper.convertToJsonObject(element, "resource pack override");
        Component title = optionalString(json, "title", PackOverrides::component);
        Component description = optionalString(json, "description", PackOverrides::component);
        Pack.Position position = optionalString(json, "default_position", s -> {
            try {
                return Pack.Position.valueOf(s.toUpperCase(Locale.ROOT));
            } catch (Exception e) {
                return null;
            }
        });
        PackCompatibility compatibility = GsonHelper.getAsBoolean(json, "force_compatible", false) ? PackCompatibility.COMPATIBLE : null;
        Boolean fixed = json.has("fixed_position") ? json.get("fixed_position").getAsBoolean() : null;
        Boolean required = GsonHelper.getAsBoolean(json, "required", false) ? Boolean.TRUE : null;
        Boolean hidden = GsonHelper.getAsBoolean(json, "hidden", false) ? Boolean.TRUE : null;
        return new Override(title, description, position, compatibility, fixed, required, hidden);
    }

    private static Component component(String text) {
        try {
            return Component.Serializer.fromJson(text, net.minecraft.core.RegistryAccess.EMPTY);
        } catch (RuntimeException e) {
            QualityLite.LOGGER.error("Bad text component in {}: {}", FILE_NAME, text);
            return null;
        }
    }

    private static <T> T optionalString(JsonObject json, String key, Function<String, T> parser) {
        return json.has(key) ? parser.apply(GsonHelper.getAsString(json, key)) : null;
    }

    private PackOverrides() {}
}
