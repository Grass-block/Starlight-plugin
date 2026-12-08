package me.gb2022.starlight.bukkit;

import me.gb2022.starlight.bukkit.api.MPLBukkitAPI;
import me.gb2022.starlight.bukkit.binder.MPLBukkitBinders;
import org.bukkit.plugin.java.JavaPlugin;
import me.gb2022.starlight.StarlightMPLCore;
import me.gb2022.starlight.mpl.APIEnvironment;
import me.gb2022.starlight.mpl.MPLManager;

public final class StarlightBukkitLoader extends JavaPlugin {
    private static StarlightBukkitLoader instance;
    private final StarlightMPLCore handle = new StarlightMPLCore();

    public static StarlightBukkitLoader instance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        MPLManager.setEnvironment(APIEnvironment.BUKKIT);
        MPLBukkitAPI.init(this.handle.getApiHolder());
        MPLBukkitBinders.init(this.handle.getApiHolder());
        //todo: load core
    }



    @Override
    public void onDisable() {
        //todo: unload core
    }
}
