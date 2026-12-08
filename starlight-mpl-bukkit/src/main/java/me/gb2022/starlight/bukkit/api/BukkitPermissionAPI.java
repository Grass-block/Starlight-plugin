package me.gb2022.starlight.bukkit.api;

import me.gb2022.starlight.mpl.api.PermissionAPI;
import me.gb2022.starlight.mpl.api.PlayerHandle;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;

public final class BukkitPermissionAPI implements PermissionAPI {

    @Override
    public boolean testPermission(PlayerHandle player, PermissionAPI.Permission permission) {
        return ((BukkitPlayerHandle) player).getHandle().hasPermission(permission.getName());
    }

    @Override
    public PermissionAPI.Permission create(String perm, PermissionAPI.PermissionDefault def) {
        return create(perm, def, "No Description");
    }

    public PermissionAPI.Permission create(String perm, PermissionAPI.PermissionDefault def, String description) {
        var apiPermission = new PermissionAPI.Permission(perm, def, description);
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
            case PermissionDefault.TRUE -> org.bukkit.permissions.PermissionDefault.TRUE;
            case PermissionDefault.FALSE -> org.bukkit.permissions.PermissionDefault.FALSE;
            case PermissionDefault.OP -> org.bukkit.permissions.PermissionDefault.OP;
            case PermissionDefault.NOT_OP -> org.bukkit.permissions.PermissionDefault.NOT_OP;
        };
    }
}
