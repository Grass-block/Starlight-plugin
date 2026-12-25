package org.atcgroup.starlight.bundle.customization;

import com.google.gson.JsonObject;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Standalone checks; requires only the project's existing Gson dependency. */
public final class ItemModelRegistryTest {
    public static void main(String[] args) throws Exception {
        var directory = Files.createTempDirectory("item-model-registry-test-");
        try {
            var path = directory.resolve("paper.json");
            var registry = new ItemModelRegistry(path);
            check(registry.register("a", "test:item/a").value() == 1, "first allocation");
            check(registry.register("b", "test:block/b").value() == 2, "second allocation");
            check(registry.register("a", "test:item/changed").value() == 1, "stable ID on update");
            var restored = new ItemModelRegistry(path);
            check(restored.register("c", "test:item/c").value() == 3, "allocation after restart");
            var other = new ItemModelRegistry(directory.resolve("stick.json"));
            check(other.register("a", "test:item/a").value() == 1, "independent base item");
            var original = new JsonObject();
            original.addProperty("parent", "minecraft:item/generated");
            var legacy = restored.legacyModel(original);
            check(!original.has("overrides"), "merge does not mutate original");
            check(legacy.get("parent").getAsString().equals("minecraft:item/generated"), "preserves vanilla model");
            var overrides = legacy.getAsJsonArray("overrides");
            check(overrides.size() == 3, "all legacy variants");
            check(overrides.get(1).getAsJsonObject().get("model").getAsString().equals("test:block/b"), "block model reference");
            var vanilla = new JsonObject();
            vanilla.add("model", ItemModelRegistry.modelNode("minecraft:item/paper"));
            vanilla.addProperty("hand_animation_on_swap", false);
            var modern = restored.modernModel(vanilla);
            var dispatch = modern.getAsJsonObject("model");
            check(dispatch.get("type").getAsString().equals("minecraft:range_dispatch"), "modern dispatch type");
            check(dispatch.getAsJsonObject("fallback").equals(vanilla.getAsJsonObject("model")), "modern fallback");
            check(modern.has("hand_animation_on_swap"), "modern root properties");
            check(dispatch.getAsJsonArray("entries").get(2).getAsJsonObject().get("threshold").getAsInt() == 3, "ordered thresholds");
            Files.writeString(directory.resolve("invalid.json"), "{\"a\":{\"value\":1,\"model\":\"test:item/a\"},\"b\":{\"value\":1,\"model\":\"test:item/b\"}}");
            try {
                new ItemModelRegistry(directory.resolve("invalid.json"));
                throw new AssertionError("accepted duplicate persisted numbers");
            } catch (IOException expected) {
                // Corrupt registries must not be silently renumbered.
            }
            try {
                registry.register("bad", "../../escape");
                throw new AssertionError("accepted invalid resource location");
            } catch (IllegalArgumentException expected) {
                check(registry.bindings().size() == 2, "invalid registration leaves registry unchanged");
            }
            System.out.println("ItemModelRegistry checks passed");
        } finally {
            try (var paths = Files.walk(directory)) {
                for (var path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
