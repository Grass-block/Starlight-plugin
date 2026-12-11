package org.starfishlab.starlight.mpl.event.player;

import org.starfishlab.starlight.mpl.api.ActorHandle;
import org.starfishlab.starlight.mpl.event.Cancellable;
import org.jetbrains.annotations.NotNull;

public final class PlayerCommandPreprocessEvent extends PlayerEvent implements Cancellable {
    private boolean cancel = false;
    private String message;

    public PlayerCommandPreprocessEvent(ActorHandle player, @NotNull String message) {
        super(player);
        this.message = message;
    }

    @Override
    public boolean isCancelled() {
        return this.cancel;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancel = cancel;
    }

    public @NotNull String getMessage() {
        return this.message;
    }

    public void setMessage(String command) throws IllegalArgumentException {
        this.message = command;
    }
}
