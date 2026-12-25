package org.atcraftmc.starlight.core.custom;

import me.gb2022.apm.local.PluginMessenger;
import net.kyori.adventure.text.ComponentLike;
import org.atcraftmc.qlib.bukkit.ComponentSerializer;
import org.atcraftmc.qlib.language.LanguageItem;
import org.atcraftmc.qlib.language.MinecraftLocale;
import org.atcraftmc.starlight.core.LocaleService;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.ItemStack;
import org.starfishlab.starlight.api.PluginMessages;

import java.util.List;
import java.util.stream.Collectors;

public abstract class CustomItem {
    public final String id;
    public final String legacyId;

    protected CustomItem(String id, String legacyId) {
        this.id = id;
        this.legacyId = legacyId;
    }

    public final String getId() {
        return id;
    }

    public abstract LanguageItem getDisplayName(ItemStack stack);

    public abstract LanguageItem getDescription(ItemStack stack);

    public abstract Material getActualBlock();

    /** Resource-pack model reference; override to bind an existing model at another location. */
    public String getModelLocation() {
        var separator = this.id.indexOf(':');
        var namespace = separator < 0 ? "starlight" : this.id.substring(0, separator);
        var path = separator < 0 ? this.id : this.id.substring(separator + 1);
        return namespace + ":" + (this instanceof CustomBlock ? "block/" : "item/") + path;
    }

    public final ItemStack createItem(int amount) {
        var stack = new ItemStack(this.getActualBlock(), amount);
        CustomMeta.setItemPDCIdentifier(stack, this.id);
        render(stack, LocaleService.locale(Bukkit.getConsoleSender()));
        return stack;
    }

    public void onItemInteractAtBlock(Player player, ItemStack stack, Block target, Action action) {
    }

    public void onItemInteractAtAir(Player player, ItemStack stack, Action action) {
    }

    public final void render(ItemStack stack, MinecraftLocale locale) {
        var n = this.getDisplayName(stack).component(locale).asComponent();
        var c = this.getDescription(stack).listComponent(locale);

        var m = stack.getItemMeta();

        try {
            m.displayName(n);
            m.lore(c.stream().map(ComponentLike::asComponent).collect(Collectors.toList()));
        } catch (Throwable e) {
            m.setDisplayName(ComponentSerializer.legacy(n));
            m.setLore(c.stream().map(ComponentSerializer::legacy).collect(Collectors.toList()));
        }

        stack.setItemMeta(m);
        PluginMessenger.broadcastListed(PluginMessages.CUSTOM_ITEM_RENDER, List.of(this, stack));
    }

    public void onItemPick(Player player, ItemStack stack) {
    }
}
