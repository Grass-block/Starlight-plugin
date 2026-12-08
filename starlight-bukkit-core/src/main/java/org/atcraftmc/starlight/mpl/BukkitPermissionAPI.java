package org.atcraftmc.starlight.mpl;

import me.gb2022.starlight.mpl.api.PermissionAPI;
import me.gb2022.starlight.mpl.api.PlayerHandle;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;

public final class BukkitPermissionAPI implements PermissionAPI {

    @Override
    public boolean testPermission(PlayerHandle player, Permission permission) {
        return ((BukkitPlayerHandle) player).getHandle().hasPermission(permission.getName());
    }

    @Override
    public Permission create(String perm, PermissionDefault def) {
        return create(perm, def, "No Description");
    }

    public Permission create(String perm, PermissionDefault def, String description) {
        var apiPermission = new Permission(perm, def, description);
        var existing = Bukkit.getPluginManager().getPermission(perm);

        if (existing == null) {
            Bukkit.getPluginManager().addPermission(new org.bukkit.permissions.Permission(
                    perm, description, toBukkitDefault(def)
            ));
        } else {
            existing.setDefault(toBukkitDefault(def));
        }

        return apiPermission;
    }

    private static org.bukkit.permissions.@NotNull PermissionDefault toBukkitDefault(PermissionDefault def) {
        return switch (def) {
            case TRUE -> org.bukkit.permissions.PermissionDefault.TRUE;
            case FALSE -> org.bukkit.permissions.PermissionDefault.FALSE;
            case OP -> org.bukkit.permissions.PermissionDefault.OP;
            case NOT_OP -> org.bukkit.permissions.PermissionDefault.NOT_OP;
        };
    }
}
