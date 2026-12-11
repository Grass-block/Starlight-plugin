package org.atcraftmc.starlight.velocity.framework;

import com.velocitypowered.api.proxy.ProxyServer;
import org.starfishlab.starlight.framework.PluginModule;
import org.atcraftmc.starlight.velocity.StarlightVelocity;

public interface VelocityModule extends PluginModule {
    default StarlightVelocity getProxy() {
        return StarlightVelocity.instance();
    }

    default ProxyServer getProxyServer() {
        return this.getProxy().getServer();
    }
}
