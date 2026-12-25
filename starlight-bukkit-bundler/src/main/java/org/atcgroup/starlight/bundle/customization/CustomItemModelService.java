package org.atcgroup.starlight.bundle.customization;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.gb2022.apm.local.ListedBroadcastEvent;
import me.gb2022.apm.local.PluginMessageHandler;
import me.gb2022.apm.local.PluginMessenger;
import me.gb2022.gluon.service.ApplicationService;
import me.gb2022.gluon.service.ServiceHolder;
import me.gb2022.gluon.service.ServiceInject;
import org.atcraftmc.starlight.core.custom.CustomBlockService;
import org.atcraftmc.starlight.core.custom.CustomItem;
import org.atcraftmc.starlight.framework.service.BukkitService;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.starfishlab.starlight.SLPluginEnvironment;
import org.starfishlab.starlight.api.PluginMessages;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@ApplicationService(id = "custom-item-model", impl = CustomItemModelService.class, export = true)
public final class CustomItemModelService implements BukkitService {
    @ServiceInject
    public static final ServiceHolder<CustomItemModelService> INSTANCE = new ServiceHolder<>();
    private final Map<Material, ItemModelRegistry> registries = new HashMap<>();
    private final Set<Material> exported = new HashSet<>();
    private Path directory;

    public static CustomItemModelService instance() {
        return INSTANCE.get();
    }

    @Override
    public synchronized void enable() {
        this.directory = SLPluginEnvironment.getPathManager().getCurrentPluginFolder()
                .append("customization").append("item-models").file().toPath();
        PluginMessenger.EVENT_BUS.registerEventListener(this);
        try {
            var blockService = CustomBlockService.instance();
            if (blockService != null) {
                var items = blockService.getRegisteredItems().values().stream()
                        .sorted(Comparator.comparing(CustomItem::getId)).toList();
                for (var item : items) {
                    register(item);
                }
            }
        } catch (RuntimeException e) {
            disable();
            throw e;
        }
    }

    @Override
    public synchronized void disable() {
        PluginMessenger.EVENT_BUS.unregisterEventListener(this);
        this.registries.clear();
        this.exported.clear();
        this.directory = null;
    }

    /** Each vanilla material owns an independent persistent ID sequence. */
    public synchronized ItemModelRegistry registry(Material material) throws IOException {
        if (this.directory == null) {
            throw new IllegalStateException("Item model service is disabled");
        }
        if (!material.isItem() || material.isAir()) {
            throw new IllegalArgumentException("Not an item material: " + material);
        }
        var registry = this.registries.get(material);
        if (registry == null) {
            registry = new ItemModelRegistry(this.directory.resolve("registry")
                    .resolve(material.getKey().getNamespace()).resolve(material.getKey().getKey() + ".json"));
            this.registries.put(material, registry);
        }
        return registry;
    }

    public synchronized ItemModelRegistry.Binding register(Material material, String id, String model) throws IOException {
        var registry = registry(material);
        var previous = registry.get(id);
        var binding = registry.register(id, model);
        if (binding.equals(previous) && this.exported.contains(material)) {
            return binding;
        }
        // A partial write must be retried on the next registration, even after the ID was saved.
        this.exported.remove(material);
        var key = material.getKey();
        var legacyPath = Path.of("assets", key.getNamespace(), "models", "item", key.getKey() + ".json");
        var modernPath = Path.of("assets", key.getNamespace(), "items", key.getKey() + ".json");
        var legacyOriginal = readOriginal(this.directory.resolve("originals/legacy").resolve(legacyPath));
        var modernOriginal = readOriginal(this.directory.resolve("originals/modern").resolve(modernPath));
        if (modernOriginal == null) {
            modernOriginal = new JsonObject();
            modernOriginal.add("model", ItemModelRegistry.modelNode(key.getNamespace() + ":item/" + key.getKey()));
        }
        ItemModelRegistry.write(this.directory.resolve("legacy-variants").resolve(legacyPath), registry.legacyVariants());
        if (legacyOriginal != null) {
            ItemModelRegistry.write(this.directory.resolve("legacy").resolve(legacyPath), registry.legacyModel(legacyOriginal));
        }
        ItemModelRegistry.write(this.directory.resolve("modern").resolve(modernPath), registry.modernModel(modernOriginal));
        this.exported.add(material);
        return binding;
    }

    private static JsonObject readOriginal(Path file) throws IOException {
        if (Files.notExists(file)) {
            return null;
        }
        try (var reader = Files.newBufferedReader(file)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (RuntimeException e) {
            throw new IOException("Invalid original item model: " + file, e);
        }
    }

    public ItemModelRegistry.Binding register(CustomItem item) {
        try {
            return register(item.getActualBlock(), item.getId(), item.getModelLocation());
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot register item model: " + item.getId(), e);
        }
    }

    /** Generate installable bindings using the resource pack's actual vanilla fallback definitions. */
    public synchronized void export(Material material, JsonObject legacyOriginal, JsonObject modernOriginal,
                                    Path output) throws IOException {
        var registry = registry(material);
        var key = material.getKey();
        ItemModelRegistry.write(output.resolve("legacy/assets").resolve(key.getNamespace())
                .resolve("models/item/" + key.getKey() + ".json"), registry.legacyModel(legacyOriginal));
        ItemModelRegistry.write(output.resolve("modern/assets").resolve(key.getNamespace())
                .resolve("items/" + key.getKey() + ".json"), registry.modernModel(modernOriginal));
    }

    @PluginMessageHandler(PluginMessages.CUSTOM_ITEM_REGISTER)
    public void onCustomItemRegister(ListedBroadcastEvent event) {
        register(event.getArgument(0, CustomItem.class));
    }

    @PluginMessageHandler(PluginMessages.CUSTOM_ITEM_RENDER)
    public void onCustomItemRender(ListedBroadcastEvent event) {
        var item = event.getArgument(0, CustomItem.class);
        var stack = event.getArgument(1, ItemStack.class);
        if (stack.getType() != item.getActualBlock()) {
            return;
        }
        var meta = stack.getItemMeta();
        if (meta != null) {
            var binding = register(item);
            meta.setCustomModelData(binding.value());
            stack.setItemMeta(meta);
        }
    }
}
