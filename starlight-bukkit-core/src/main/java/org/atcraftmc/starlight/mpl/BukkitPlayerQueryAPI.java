package org.atcraftmc.starlight.mpl;

import org.starfishlab.starlight.mpl.api.ActorHandle;
import org.starfishlab.starlight.mpl.api.PlayerQueryAPI;
import org.bukkit.Bukkit;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class BukkitPlayerQueryAPI implements PlayerQueryAPI {
    @Override
    public Set<ActorHandle> getOnlinePlayers() {
        return Bukkit.getOnlinePlayers().stream().map(BukkitActorHandle::new).collect(Collectors.toSet());
    }

    @Override
    public Set<ActorHandle> getOfflinePlayers() {
        return Bukkit.getOnlinePlayers().stream().map(BukkitActorHandle::new).collect(Collectors.toSet());
    }

    @Override
    public Optional<ActorHandle> getPlayer(String name) {
        return Optional.ofNullable(Bukkit.getPlayerExact(name)).map(BukkitActorHandle::new);
    }

    @Override
    public Optional<ActorHandle> getPlayer(UUID uuid) {
        return Optional.ofNullable(Bukkit.getPlayer(uuid)).map(BukkitActorHandle::new);
    }
}
