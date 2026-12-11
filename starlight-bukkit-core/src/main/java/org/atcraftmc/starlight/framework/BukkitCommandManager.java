package org.atcraftmc.starlight.framework;

import org.atcraftmc.qlib.command.LegacyCommandManager;
import org.atcraftmc.starlight.core.permission.PermissionService;
import org.atcraftmc.starlight.mpl.BukkitActorHandle;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginIdentifiableCommand;
import org.bukkit.plugin.Plugin;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.incendo.cloud.CloudCapability;
import org.incendo.cloud.Command;
import org.incendo.cloud.component.CommandComponent;
import org.incendo.cloud.internal.CommandRegistrationHandler;
import org.incendo.cloud.suggestion.Suggestion;
import org.jetbrains.annotations.NotNull;
import org.starfishlab.starlight.framework.CloudCommandManager;
import org.starfishlab.starlight.mpl.api.ActorHandle;

import java.util.*;
import java.util.logging.Level;

public final class BukkitCommandManager extends CloudCommandManager {
    public BukkitCommandManager(Plugin holder) {
        this(new BukkitRegisterHandler(holder));
    }

    private BukkitCommandManager(BukkitRegisterHandler registration) {
        super(registration);
        registration.manager = this;
        this.registerCapability(CloudCapability.StandardCapabilities.ROOT_COMMAND_DELETION);
        this.registerDefaultExceptionHandlers(
                message -> ((BukkitActorHandle) message.first().sender()).getHandle().sendMessage(
                        ChatColor.RED + this.captionFormatter().formatCaption(
                                message.second(), message.first().sender(),
                                this.captionRegistry()
                                    .caption(message.second(), message.first().sender()), message.third())),
                error -> registration.holder.getLogger().log(Level.SEVERE, error.first(), error.second())
        );
    }

    @Override
    public boolean hasPermission(@NonNull ActorHandle sender, @NonNull String permission) {
        if (permission.isEmpty()) {
            return true;
        }

        if (permission.startsWith("+") || permission.startsWith("-") || permission.startsWith("!")) {
            return ((BukkitActorHandle) sender).getHandle().hasPermission(PermissionService.getPermission(permission));
        }

        return ((BukkitActorHandle) sender).getHandle().hasPermission(permission);
    }

    public static final class BukkitRegisterHandler implements CommandRegistrationHandler<ActorHandle> {
        private final Plugin holder;
        private final CommandMap commandMap;
        private final Map<String, org.bukkit.command.Command> knownCommands;
        private final Map<String, CloudBukkitCommand> commands = new HashMap<>();
        private final Map<String, Set<String>> registeredAliases = new HashMap<>();
        private BukkitCommandManager manager;

        public BukkitRegisterHandler(Plugin holder) {
            this.holder = Objects.requireNonNull(holder, "holder");
            this.commandMap = Bukkit.getServer().getCommandMap();
            this.knownCommands = this.commandMap.getKnownCommands();
        }

        @Override
        public boolean registerCommand(@NonNull Command<ActorHandle> command) {
            if (this.manager == null) {
                throw new IllegalStateException("Registration handler is not attached to a command manager");
            }
            var root = command.rootComponent();
            var name = root.name();
            var namespace = this.holder.getName().toLowerCase(Locale.ROOT);
            var bukkitCommand = this.commands.get(name);

            if (bukkitCommand == null) {
                bukkitCommand = this.manager.new CloudBukkitCommand(this.manager, name);
                bukkitCommand.setDescription(command.commandDescription().description().textDescription());
                bukkitCommand.setAliases(new ArrayList<>(root.alternativeAliases()));
                // A false result only means the unqualified name is occupied. Bukkit still
                // registers the namespaced command, so it must remain tracked for deletion.
                LegacyCommandManager.register(bukkitCommand, this.holder.getName().toLowerCase());
                this.commands.put(name, bukkitCommand);
                this.registeredAliases.put(name, new HashSet<>(root.aliases()));
            } else {
                var aliases = this.registeredAliases.get(name);
                for (var alias : root.alternativeAliases()) {
                    if (aliases.add(alias)) {
                        LegacyCommandManager.getCommandMap().register(alias, namespace, bukkitCommand);
                    }
                }
            }
            return true;
        }

        @Override
        public void unregisterRootCommand(@NonNull CommandComponent<ActorHandle> rootCommand) {
            var command = this.commands.remove(rootCommand.name());
            this.registeredAliases.remove(rootCommand.name());
            if (command == null) {
                return;
            }
            this.knownCommands.entrySet().removeIf(entry -> entry.getValue() == command);
            command.unregister(this.commandMap);
        }

        public Plugin getHolder() {
            return holder;
        }
    }

    public final class CloudBukkitCommand extends org.bukkit.command.Command implements PluginIdentifiableCommand {
        private final CloudCommandManager manager;

        public CloudBukkitCommand(CloudCommandManager manager, String name) {
            super(name);
            this.manager = manager;
        }

        @Override
        public @NotNull Plugin getPlugin() {
            return ((BukkitRegisterHandler) BukkitCommandManager.this.commandRegistrationHandler()).getHolder();
        }

        @Override
        public boolean execute(@NotNull CommandSender sender, @NotNull String label, String[] args) {
            var handle = BukkitActorHandle.wrap(sender);
            // Cloud parses the canonical root, including for Bukkit aliases and namespace labels.
            var input = this.getName() + (args.length == 0 ? "" : " " + String.join(" ", args));
            this.manager.commandExecutor().executeCommand(handle, input);

            return true;
        }

        @Override
        public @NotNull List<String> tabComplete(@NotNull CommandSender sender, @NotNull String alias, @NotNull String[] args) {
            var handle = BukkitActorHandle.wrap(sender);
            var input = this.getName() + " " + String.join(" ", args);
            return this.manager.suggestionFactory().suggestImmediately(handle, input).list().stream()
                               .map(Suggestion::suggestion)
                               .toList();
        }
    }
}
