package org.starfishlab.starlight.mpl.api;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface PlayerQueryAPI {
    Set<ActorHandle> getOnlinePlayers();

    Set<ActorHandle> getOfflinePlayers();

    Optional<ActorHandle> getPlayer(String name);

    Optional<ActorHandle> getPlayer(UUID uuid);
}
