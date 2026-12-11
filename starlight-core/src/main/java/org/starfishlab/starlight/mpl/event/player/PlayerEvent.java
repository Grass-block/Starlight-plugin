package org.starfishlab.starlight.mpl.event.player;

import org.starfishlab.starlight.mpl.api.ActorHandle;

public abstract class PlayerEvent {
    private final ActorHandle handle;

    public PlayerEvent(ActorHandle handle) {
        this.handle = handle;
    }

    public ActorHandle getHandle() {
        return handle;
    }
}
