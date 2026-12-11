package org.atcraftmc.starlight.mpl;

import org.atcraftmc.qlib.bukkit.QLib;
import org.starfishlab.starlight.mpl.api.ActorHandle;
import org.atcraftmc.qlib.audience.PointedAudience;
import org.bukkit.Bukkit;
import org.bukkit.command.BlockCommandSender;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public final class BukkitActorHandle extends ActorHandle {
    public static final UUID CONSOLE_UUID = UUID.fromString("00000000-0000-0000-0000-000000000000");
    public static final BukkitActorHandle CONSOLE = new BukkitActorHandle(Bukkit.getConsoleSender(), CONSOLE_UUID);

    private CommandSender handle;

    public static BukkitActorHandle wrap(CommandSender sender) {
        if (sender instanceof Entity entity) {
            return new BukkitActorHandle(entity);
        }

        if (sender instanceof ConsoleCommandSender) {
            return CONSOLE;
        }

        if (sender instanceof BlockCommandSender block) {
            return new BukkitActorHandle(block);
        }

        throw new IllegalArgumentException("Cannot determine current type: " + sender.getClass().getName());
    }

    static UUID calculateIdentity(BlockCommandSender sender) {
        var location = sender.getBlock().getLocation();
        var worldId = location.getWorld().getName();
        var x = location.getBlockX();
        var y = location.getBlockY();
        var z = location.getBlockZ();

        return UUID.nameUUIDFromBytes((worldId + ":" + x + ":" + y + ":" + z).getBytes(StandardCharsets.UTF_8));
    }

    private BukkitActorHandle(CommandSender handle, UUID identity) {
        super(identity);
        this.handle = handle;
    }

    public BukkitActorHandle(Entity handle) {
        this(handle, handle.getUniqueId());
    }

    public BukkitActorHandle(BlockCommandSender handle) {
        super(calculateIdentity(handle));
        this.handle = handle;
    }

    public Player getHandleAsPlayer() {
        return (Player) handle;
    }

    public CommandSender getHandle() {
        if (this.handle == null) {
            throw new IllegalStateException("Target handle out of scope!");
        }
        return handle;
    }

    @Override
    public String getUsername() {
        if (this.handle == null) {
            throw new IllegalStateException("Target handle out of scope!");
        }
        return this.handle.getName();
    }

    @Override
    public PointedAudience audience() {
        return QLib.audience(this.handle).pointed();
    }

    @Override
    public boolean isPlayer() {
        return this.handle instanceof Player;
    }

    @Override
    public boolean isConsole() {
        return this.handle instanceof ConsoleCommandSender;
    }

    @Override
    public boolean isEntity() {
        return this.handle instanceof Entity;
    }

    public void setHandle(Player player) {
        this.handle = player;
    }
}
