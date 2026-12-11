package org.atcraftmc.starlight.core.platform;

import me.gb2022.commons.compatibility.APIIncompatibleException;
import org.bukkit.Bukkit;
import org.starfishlab.starlight.util.Compatibility;

public interface BukkitCompatibility {
    static void requirePDC() {
        Compatibility.requireClass(() -> Class.forName("org.bukkit.persistence.PersistentDataHolder"));
    }

    static void blackListPlatform(APIProfile... platform) {
        for (APIProfile profile : platform) {
            if (APIProfileTest.getAPIProfile() == profile) {
                throw new APIIncompatibleException("Unsupported platform: " + profile.name);
            }
        }
    }

    static void requirePlugin(String name) {
        if (Bukkit.getPluginManager().getPlugin(name) == null) {
            throw new APIIncompatibleException("Plugin not found: " + name);
        }
    }
}
