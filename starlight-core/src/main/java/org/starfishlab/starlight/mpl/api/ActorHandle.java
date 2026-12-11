package org.starfishlab.starlight.mpl.api;

import org.atcraftmc.qlib.audience.PointedAudience;

import java.util.UUID;

public abstract class ActorHandle {
    private final UUID uuid;

    public ActorHandle(UUID uuid) {
        this.uuid = uuid;
    }

    public final UUID getUniqueId() {
        return uuid;
    }

    public abstract PointedAudience audience();

    public abstract String getUsername();

    public abstract boolean isPlayer();

    public abstract boolean isConsole();

    public abstract boolean isEntity();
}
