package me.gb2022.starlight.bukkit.api;

import org.bukkit.Bukkit;
import me.gb2022.starlight.mpl.api.PlayerHandle;
import me.gb2022.starlight.mpl.api.PlayerQueryAPI;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class BukkitPlayerQueryAPI implements PlayerQueryAPI {
    @Override
    public Set<PlayerHandle> getOnlinePlayers() {
        return Bukkit.getOnlinePlayers().stream().map(BukkitPlayerHandle::new).collect(Collectors.toSet());
    }

    @Override
    public Set<PlayerHandle> getOfflinePlayers() {
        return Bukkit.getOnlinePlayers().stream().map(BukkitPlayerHandle::new).collect(Collectors.toSet());
    }

    @Override
    public Optional<PlayerHandle> getPlayer(String name) {
        return Optional.ofNullable(Bukkit.getPlayerExact(name)).map(BukkitPlayerHandle::new);
    }

    @Override
    public Optional<PlayerHandle> getPlayer(UUID uuid) {
        return Optional.ofNullable(Bukkit.getPlayer(uuid)).map(BukkitPlayerHandle::new);
    }
}
