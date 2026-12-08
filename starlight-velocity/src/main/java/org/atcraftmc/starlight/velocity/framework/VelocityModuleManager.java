package org.atcraftmc.starlight.velocity.framework;

import me.gb2022.gluon.ModularApplicationContext;
import org.atcraftmc.starlight.framework.PluginModuleManager;
import org.atcraftmc.starlight.util.PluginAutoRegManager;
import org.atcraftmc.starlight.util.PluginDependencyInjector;
import me.gb2022.starlight.mpl.MPLManager;

public final class VelocityModuleManager extends PluginModuleManager {
    public VelocityModuleManager(ModularApplicationContext context) {
        super(context,new MPLManager());//todo
    }

    @Override
    public PluginDependencyInjector createDependencyInjector() {
        return new VelocityDependencyInjector();
    }

    @Override
    public PluginAutoRegManager createAutoRegManager() {
        return new VelocityAutoRegManager();
    }
}
