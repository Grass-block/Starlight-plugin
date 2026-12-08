package me.gb2022.starlight.bukkit.api;

import me.gb2022.starlight.mpl.MPLManager;
import me.gb2022.starlight.mpl.api.PermissionAPI;
import me.gb2022.starlight.mpl.api.PlayerLocationAPI;
import me.gb2022.starlight.mpl.api.PlayerQueryAPI;
import me.gb2022.starlight.mpl.api.PlayerSoundAPI;

public interface MPLBukkitAPI {

    static void init(MPLManager holder) {
        holder.registerAPI(PermissionAPI.class, new BukkitPermissionAPI());
        holder.registerAPI(PlayerLocationAPI.class, new BukkitLocationAPI());
        holder.registerAPI(PlayerSoundAPI.class, new BukkitSoundAPI());
        holder.registerAPI(PlayerQueryAPI.class,new BukkitPlayerQueryAPI());
    }
}
