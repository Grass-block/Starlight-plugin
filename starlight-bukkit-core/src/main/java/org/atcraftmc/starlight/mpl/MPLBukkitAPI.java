package org.atcraftmc.starlight.mpl;

import org.starfishlab.starlight.mpl.MPLManager;
import org.starfishlab.starlight.mpl.api.PermissionAPI;
import org.starfishlab.starlight.mpl.api.PlayerLocationAPI;
import org.starfishlab.starlight.mpl.api.PlayerQueryAPI;
import org.starfishlab.starlight.mpl.api.PlayerSoundAPI;

public interface MPLBukkitAPI {

    static void init(MPLManager holder) {
        holder.registerAPI(PermissionAPI.class, new BukkitPermissionAPI());
        holder.registerAPI(PlayerLocationAPI.class, new BukkitLocationAPI());
        holder.registerAPI(PlayerSoundAPI.class, new BukkitSoundAPI());
        holder.registerAPI(PlayerQueryAPI.class,new BukkitPlayerQueryAPI());
    }
}
