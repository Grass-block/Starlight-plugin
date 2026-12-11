package org.starfishlab.starlight.mpl.event.player;

import org.starfishlab.starlight.mpl.api.ActorHandle;
import org.starfishlab.starlight.mpl.event.Cancellable;
import org.jetbrains.annotations.NotNull;

import java.util.IllegalFormatException;

public final class PlayerPreChatEvent extends PlayerEvent implements Cancellable {
    private boolean cancel = false;
    private String message;
    private String format = "<%1$s> %2$s";

    public PlayerPreChatEvent(ActorHandle who, @NotNull String message) {
        super(who);
        this.message = message;
    }

    public @NotNull String getMessage() {
        return this.message;
    }

    public void setMessage(@NotNull String message) {
        this.message = message;
    }

    public @NotNull String getFormat() {
        return this.format;
    }

    public void setFormat(@NotNull String format) throws IllegalFormatException, NullPointerException {
        try {
            String.format(format, this.getHandle().getUsername(), this.message);
        } catch (RuntimeException var3) {
            RuntimeException ex = var3;
            ex.fillInStackTrace();
            throw ex;
        }

        this.format = format;
    }

    @Override
    public boolean isCancelled() {
        return this.cancel;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancel = cancel;
    }
}
