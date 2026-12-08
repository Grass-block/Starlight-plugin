package me.gb2022.starlight.mpl.event.player;

import me.gb2022.starlight.mpl.api.PlayerHandle;
import me.gb2022.starlight.mpl.event.Cancellable;
import org.jetbrains.annotations.NotNull;

public final class PlayerCommandPreprocessEvent extends PlayerEvent implements Cancellable {
    private boolean cancel = false;
    private String message;

    public PlayerCommandPreprocessEvent(PlayerHandle player, @NotNull String message) {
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
