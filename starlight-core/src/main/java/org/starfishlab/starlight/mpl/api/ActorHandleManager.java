package org.starfishlab.starlight.mpl.api;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public abstract class ActorHandleManager<C extends ActorHandle> {
    private final ConcurrentHashMap<UUID, C> handles = new ConcurrentHashMap<>();

    public final ConcurrentHashMap<UUID, C> getHandles() {
        return handles;
    }

    public C getHandle(final UUID handleId) {
        return this.handles.computeIfAbsent(handleId, (k) -> wrap(handleId));
    }

    public abstract C wrap(UUID uuid);
}
