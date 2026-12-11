package org.atcraftmc.starlight.internal.command;

import org.atcraftmc.qlib.bukkit.QLib;
import org.atcraftmc.qlib.command.AbstractCommand;
import org.atcraftmc.qlib.command.BukkitCommand;
import org.atcraftmc.qlib.command.LegacyCommandManager;
import org.atcraftmc.starlight.ProductInfo;
import org.atcraftmc.starlight.Starlight;
import org.atcraftmc.starlight.StarlightBukkitCore;
import org.atcraftmc.starlight.core.platform.APIProfileTest;
import org.atcraftmc.starlight.core.platform.BukkitUtil;
import org.atcraftmc.starlight.migration.QuarkDataImporter;
import org.atcraftmc.starlight.mpl.BukkitActorHandle;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.server.ServerCommandEvent;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.incendo.cloud.annotations.Permission;
import org.incendo.cloud.annotations.suggestion.Suggestions;
import org.starfishlab.starlight.mpl.api.ActorHandle;
import org.starfishlab.starlight.util.ExceptionUtil;

import java.util.Set;

public interface InternalCommands {
    Listener INVALID_COMMAND_WARN = new InvalidCommandWarn();
    AbstractCommand[] COMMANDS = new AbstractCommand[]{StarlightPluginCommand.INSTANCE};

    static void register() {
        if (APIProfileTest.isFoliaServer()) {
            BukkitUtil.registerEventListener(INVALID_COMMAND_WARN);
        }

        for (AbstractCommand cmd : COMMANDS) {
            try {
                StarlightBukkitCore.instance().getCommandManager().register(cmd);
            } catch (Exception e) {
                Starlight.instance()
                         .getLogger()
                         .severe("failed to register internal command %s: %s".formatted(cmd.getClass()
                                                                                           .getAnnotation(BukkitCommand.class)
                                                                                           .name(), ExceptionUtil.getMessage(e)));
            }
        }

    }

    static void unregister() {
        for (AbstractCommand command : COMMANDS) {
            try {
                StarlightBukkitCore.instance().getCommandManager().unregister(command);
            } catch (Exception e) {
                Starlight.instance()
                         .getLogger()
                         .severe("failed to unregister internal command %s: %s".formatted(command.getClass()
                                                                                                 .getAnnotation(BukkitCommand.class)
                                                                                                 .name(), ExceptionUtil.getMessage(e)));
            }
        }
    }

    //bukkit
    @Command("starlight_27_1 update-data <task>")
    @Permission("-starlight.admin.migration")
    static void updateData(ActorHandle handle, @Argument(value = "task",suggestions = "data-importers") String task) {
        var l = StarlightBukkitCore.instance().coreLanguage();

        if (!QuarkDataImporter.has(task)) {
            l.item("data-update:none").send(handle.audience(), task);
            return;
        }

        l.item("data-update:start").send(handle.audience(), task);

        QLib.task().async().run(() -> {
            QuarkDataImporter.runDataUpdater(task);
            l.item("data-update:done").send(handle.audience());
        });
    }

    @Suggestions("data-importers")
    static Set<String> warpNames() {
        return QuarkDataImporter.handlers();

        //todo:ex input.lastRemainingToken();
    }


    @Command("starlight_27_1 info")
    @Permission("-starlight.public.info")
    static void sendStats(ActorHandle handle) {
        ProductInfo.sendStatsDisplay(((BukkitActorHandle) handle).getHandle());
    }

    //bukkit
    @Command("starlight_27_1 sync-commands")
    @Permission("+starlight.public.commands")
    static void syncCommands(ActorHandle handle) {
        var l = StarlightBukkitCore.instance().coreLanguage();

        LegacyCommandManager.sync();
        l.item("command:sync-commands").send(handle.audience());
    }

    @Command("starlight_27_1 info")
    @Permission("+starlight.public.info")
    static void sendInfo(ActorHandle handle) {
        ProductInfo.sendInfoDisplay(((BukkitActorHandle) handle).getHandle());
    }


    final class InvalidCommandWarn implements Listener {
        @EventHandler
        public void onCommand(ServerCommandEvent event) {
            if (event.getCommand().startsWith("reload")) {
                StarlightBukkitCore.instance()
                                   .coreLanguage()
                                   .item("folia-compat:reload-warn")
                                   .send(QLib.audience(event.getSender()));
                //event.setCancelled(true);
            }
        }

        @EventHandler
        public void onCommand(PlayerCommandPreprocessEvent event) {
            if (event.getMessage().startsWith("/reload")) {
                StarlightBukkitCore.instance()
                                   .coreLanguage()
                                   .item("folia-compat:reload-warn")
                                   .send(QLib.audience(event.getPlayer()));
                //event.setCancelled(true);
            }
        }
    }
}
