package org.starfishlab.starlight.internal;

import org.atcraftmc.qlib.bukkit.QLib;
import org.atcraftmc.qlib.language.LanguageEntry;
import org.atcraftmc.qlib.texts.ComponentBlock;
import org.incendo.cloud.annotations.Command;
import org.incendo.cloud.annotations.Permission;
import org.starfishlab.starlight.SharedObjects;
import org.starfishlab.starlight.StarlightCore;
import org.starfishlab.starlight.mpl.api.ActorHandle;
import org.starfishlab.starlight.util.dependency.LibraryManager;

import java.io.File;
import java.net.URISyntaxException;
import java.util.Date;
import java.util.Map;

public interface LibraryCommand {
    static LibraryManager getLibraryManager() {
        return StarlightCore.INSTANCE.getLibraryManager();
    }

    static LanguageEntry language() {
        return null;//todo
    }


    @Command("starlight_27_1 libraries clear")
    @Permission("-starlight.admin.library")
    static void clearCache(ActorHandle handle) {
        getLibraryManager().clearCache();
        language().item("clear-cache").send(handle.audience());
    }

    @Command("starlight_27_1 libraries list")
    @Permission("-starlight.admin.library")
    static void listLibraries(ActorHandle handle) {
        var paths = getLibraryManager().getLoadedURLs();
        var locale = handle.audience().locale();
        var language = language();
        var list = new ComponentBlock();

        list.add(language.item("list").component(locale).asComponent());

        paths.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach((e) -> {
            var id = e.getKey();
            var lib = e.getValue();


            File file;
            try {
                file = new File(lib.toURI());
            } catch (URISyntaxException ex) {
                throw new RuntimeException(ex);
            }

            var component = language.item("list-item").component(locale, id);
            var hover = language.item("list-hover").component(
                    locale,
                    id,
                    file.getName(),
                    file.length() / 1024,
                    SharedObjects.DATE_FORMAT.format(new Date(file.lastModified())),
                    file.getAbsolutePath()
            );

            var line = component.asComponent().hoverEvent(hover.asComponent().asHoverEvent());
            list.add(line);
        });

        handle.audience().sendMessage(QLib.textEngine().renderString("{#line}"));
        handle.audience().sendMessage(list.asComponent());
        handle.audience().sendMessage(QLib.textEngine().renderString("{#line}"));
    }
}
