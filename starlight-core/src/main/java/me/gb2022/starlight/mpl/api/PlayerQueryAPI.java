package me.gb2022.starlight.mpl.api;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface PlayerQueryAPI {
    Set<PlayerHandle> getOnlinePlayers();

    Set<PlayerHandle> getOfflinePlayers();

    Optional<PlayerHandle> getPlayer(String name);

    Optional<PlayerHandle> getPlayer(UUID uuid);
}
