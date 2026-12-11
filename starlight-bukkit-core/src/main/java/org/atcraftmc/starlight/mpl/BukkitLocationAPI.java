package org.atcraftmc.starlight.mpl;

import me.gb2022.commons.reflect.method.MethodHandle;
import me.gb2022.commons.reflect.method.MethodHandleRO1;
import org.starfishlab.starlight.mpl.api.ActorHandle;
import org.starfishlab.starlight.mpl.api.PlayerLocationAPI;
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
    public CompletableFuture<?> teleport(ActorHandle handle, Location location) {
        var world = Bukkit.getWorld(location.getWorld());
        var loc = new org.bukkit.Location(world, location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch());

        return TELEPORT.invoke(((BukkitActorHandle) handle).getHandleAsPlayer(), loc);
    }

    @Override
    public Location getLocation(ActorHandle handle) {
        var loc = ((BukkitActorHandle) handle).getHandleAsPlayer().getLocation();

        var world = loc.getWorld().getName();
        var x = loc.getX();
        var y = loc.getY();
        var z = loc.getZ();
        var yaw = loc.getYaw();
        var pitch = loc.getPitch();

        return new Location(world, x, y, z, yaw, pitch);
    }
}
