package me.gb2022.starlight.bukkit.api;

import me.gb2022.commons.reflect.method.MethodHandle;
import me.gb2022.commons.reflect.method.MethodHandleRO1;
import me.gb2022.starlight.mpl.api.PlayerHandle;
import me.gb2022.starlight.mpl.api.PlayerLocationAPI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.concurrent.CompletableFuture;

public final class BukkitLocationAPI implements PlayerLocationAPI {
    @SuppressWarnings("Convert2MethodRef")
    private static final MethodHandleRO1<Player, CompletableFuture<?>, org.bukkit.Location> TELEPORT = MethodHandle.select((ctx) -> {
        ctx.attempt(() -> Player.class.getMethod("teleportAsync", org.bukkit.Location.class), (p, loc) -> p.teleportAsync(loc));
        ctx.dummy((p, loc) -> {
            p.teleport(loc);
            var f = new CompletableFuture<>();
            f.complete(loc);
            return f;
        });
    });

    @Override
    public CompletableFuture<?> teleport(PlayerHandle handle, Location location) {
        var world = Bukkit.getWorld(location.getWorld());
        var loc = new org.bukkit.Location(world, location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch());

        return TELEPORT.invoke(((BukkitPlayerHandle) handle).getHandle(), loc);
    }

    @Override
    public Location getLocation(PlayerHandle handle) {
        var loc = ((BukkitPlayerHandle) handle).getHandle().getLocation();

        var world = loc.getWorld().getName();
        var x = loc.getX();
        var y = loc.getY();
        var z = loc.getZ();
        var yaw = loc.getYaw();
        var pitch = loc.getPitch();

        return new Location(world, x, y, z, yaw, pitch);
    }
}
