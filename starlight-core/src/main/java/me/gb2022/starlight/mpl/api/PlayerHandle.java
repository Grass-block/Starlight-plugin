package me.gb2022.starlight.mpl.api;

import org.atcraftmc.qlib.audience.PointedAudience;

import java.util.UUID;

public abstract class PlayerHandle {
    private final UUID uuid;

    public PlayerHandle(UUID uuid) {
        this.uuid = uuid;
    }

    public final UUID getUniqueId() {
        return uuid;
    }

    public abstract PointedAudience audience();

    public abstract String getUsername();
}
