package me.gb2022.starlight.mpl.event.player;

import me.gb2022.starlight.mpl.api.PlayerHandle;

public abstract class PlayerEvent {
    private final PlayerHandle handle;

    public PlayerEvent(PlayerHandle handle) {
        this.handle = handle;
    }

    public PlayerHandle getHandle() {
        return handle;
    }
}
