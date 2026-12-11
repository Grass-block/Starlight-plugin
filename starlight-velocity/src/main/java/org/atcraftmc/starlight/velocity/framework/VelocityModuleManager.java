package org.atcraftmc.starlight.velocity.framework;

import me.gb2022.gluon.ModularApplicationContext;
import org.starfishlab.starlight.framework.PluginModuleManager;
import org.starfishlab.starlight.util.PluginAutoRegManager;
import org.starfishlab.starlight.util.PluginDependencyInjector;
import org.starfishlab.starlight.mpl.MPLManager;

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
