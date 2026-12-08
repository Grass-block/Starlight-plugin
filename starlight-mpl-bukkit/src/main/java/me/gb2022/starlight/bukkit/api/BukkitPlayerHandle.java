package me.gb2022.starlight.bukkit.api;

import org.atcraftmc.qlib.audience.PointedAudience;
import me.gb2022.starlight.mpl.api.PlayerHandle;
import org.bukkit.entity.Player;

public final class BukkitPlayerHandle extends PlayerHandle {
    private final Player handle;

    public BukkitPlayerHandle(Player handle) {
        super(handle.getUniqueId());
        this.handle = handle;
    }

    public Player getHandle() {
        return handle;
    }

    @Override
    public String getUsername() {
        return this.handle.getName();
    }

    @Override
    public PointedAudience audience() {
        return null;//todo
    }
}
