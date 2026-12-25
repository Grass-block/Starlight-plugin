package org.atcraftmc.starlight.framework.command;

import org.atcraftmc.starlight.mpl.BukkitActorHandle;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.context.CommandInput;
import org.incendo.cloud.parser.ArgumentParseResult;
import org.incendo.cloud.parser.ArgumentParser;
import org.incendo.cloud.suggestion.BlockingSuggestionProvider;
import org.starfishlab.starlight.mpl.api.ActorHandle;

import java.util.stream.Collectors;

public final class MPBukkitPlayerParser implements ArgumentParser<ActorHandle, ActorHandle>, BlockingSuggestionProvider.Strings<ActorHandle> {
    @Override
    public @NonNull ArgumentParseResult<@NonNull ActorHandle> parse(@NonNull CommandContext<@NonNull ActorHandle> commandContext, @NonNull CommandInput commandInput) {
        var player = Bukkit.getPlayerExact(commandInput.lastRemainingToken());

        if (player == null) {
            return ArgumentParseResult.failure(new IllegalArgumentException("Player not found: " + commandInput.lastRemainingToken()));
        }

        return ArgumentParseResult.success(BukkitActorHandle.wrap(player));
    }

    @Override
    public @NonNull Iterable<@NonNull String> stringSuggestions(@NonNull CommandContext<ActorHandle> commandContext, @NonNull CommandInput input) {
        return Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toSet());
    }
}
