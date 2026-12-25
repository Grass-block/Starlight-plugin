package org.atcgroup.starlight.bundle.customization;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Persistent, append-only custom-model-data assignments for one base item. */
public final class ItemModelRegistry {
    // Both legacy predicates and modern custom-model-data floats must represent every ID exactly.
    private static final int MAX_VALUE = 16_777_215;
    private final Path file;
    private final Map<String, Binding> bindings = new LinkedHashMap<>();

    public ItemModelRegistry(Path file) throws IOException {
        this.file = file;
        if (!Files.exists(file)) {
            return;
        }
        try (var reader = Files.newBufferedReader(file)) {
            var root = JsonParser.parseReader(reader).getAsJsonObject();
            var used = new HashSet<Integer>();
            for (var entry : root.entrySet()) {
                var value = entry.getValue().getAsJsonObject();
                var number = value.get("value").getAsBigDecimal().intValueExact();
                if (number < 1 || number > MAX_VALUE || !used.add(number)) {
                    throw new IllegalArgumentException("Invalid or duplicate model number: " + number);
                }
                var binding = new Binding(entry.getKey(), number, modelLocation(value.get("model").getAsString()));
                this.bindings.put(binding.id(), binding);
            }
        } catch (RuntimeException e) {
            throw new IOException("Invalid model registry: " + file, e);
        }
    }

    /** Re-registering an ID updates its model without renumbering it. IDs are never recycled. */
    synchronized Binding register(String id, String model) throws IOException {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Model ID must not be blank");
        }
        model = modelLocation(model);
        var existing = this.bindings.get(id);
        if (existing != null && existing.model().equals(model)) {
            return existing;
        }
        var number = existing == null
                ? this.bindings.values().stream().mapToInt(Binding::value).max().orElse(0) + 1
                : existing.value();
        if (number > MAX_VALUE) {
            throw new IllegalStateException("Custom model data registry exhausted");
        }
        var binding = new Binding(id, number, model);
        this.bindings.put(id, binding);
        try {
            save();
        } catch (IOException e) {
            if (existing == null) {
                this.bindings.remove(id);
            } else {
                this.bindings.put(id, existing);
            }
            throw e;
        }
        return binding;
    }

    public synchronized Binding get(String id) {
        return this.bindings.get(id);
    }

    public synchronized List<Binding> bindings() {
        return this.bindings.values().stream().sorted(Comparator.comparingInt(Binding::value)).toList();
    }

    /** A fragment to merge into the original pre-1.21.4 item model, preserving its parent/textures. */
    public synchronized JsonObject legacyVariants() {
        var root = new JsonObject();
        var overrides = new JsonArray();
        for (var binding : bindings()) {
            var predicate = new JsonObject();
            predicate.addProperty("custom_model_data", binding.value());
            var override = new JsonObject();
            override.add("predicate", predicate);
            override.addProperty("model", binding.model());
            overrides.add(override);
        }
        root.add("overrides", overrides);
        return root;
    }

    /** Append custom variants after vanilla predicates, leaving the supplied model untouched. */
    public synchronized JsonObject legacyModel(JsonObject original) {
        var root = Objects.requireNonNull(original).deepCopy();
        var overrides = root.has("overrides") ? root.getAsJsonArray("overrides") : new JsonArray();
        overrides.addAll(legacyVariants().getAsJsonArray("overrides"));
        root.add("overrides", overrides);
        return root;
    }

    /** Complete 1.21.4+ item definition, with the original item definition as its fallback. */
    public synchronized JsonObject modernModel(JsonObject original) {
        var root = Objects.requireNonNull(original).deepCopy();
        var fallback = Objects.requireNonNull(root.get("model"), "Missing fallback model");
        var dispatch = new JsonObject();
        dispatch.addProperty("type", "minecraft:range_dispatch");
        dispatch.addProperty("property", "minecraft:custom_model_data");
        dispatch.addProperty("index", 0);
        dispatch.add("fallback", fallback);
        var entries = new JsonArray();
        for (var binding : bindings()) {
            var entry = new JsonObject();
            entry.addProperty("threshold", binding.value());
            entry.add("model", modelNode(binding.model()));
            entries.add(entry);
        }
        dispatch.add("entries", entries);
        root.add("model", dispatch);
        return root;
    }

    public static JsonObject modelNode(String model) {
        var node = new JsonObject();
        node.addProperty("type", "minecraft:model");
        node.addProperty("model", modelLocation(model));
        return node;
    }

    private void save() throws IOException {
        var root = new JsonObject();
        for (var binding : bindings()) {
            var value = new JsonObject();
            value.addProperty("value", binding.value());
            value.addProperty("model", binding.model());
            root.add(binding.id(), value);
        }
        write(this.file, root);
    }

    static void write(Path file, JsonObject json) throws IOException {
        var absolute = file.toAbsolutePath();
        Files.createDirectories(absolute.getParent());
        var temporary = Files.createTempFile(absolute.getParent(), "model-", ".tmp");
        try {
            Files.writeString(temporary, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(json) + "\n");
            try {
                Files.move(temporary, absolute, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, absolute, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static String modelLocation(String model) {
        Objects.requireNonNull(model, "model");
        var location = model.contains(":") ? model : "minecraft:" + model;
        if (!location.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") || location.contains("..")) {
            throw new IllegalArgumentException("Invalid model location: " + model);
        }
        return location;
    }

    public record Binding(String id, int value, String model) {
    }
}
