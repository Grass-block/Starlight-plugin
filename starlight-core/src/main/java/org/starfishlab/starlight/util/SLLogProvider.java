package org.starfishlab.starlight.util;

import me.gb2022.gluon.LogProvider;
import me.gb2022.gluon.module.ModuleContainer;
import me.gb2022.gluon.service.ServiceContainer;
import org.apache.logging.log4j.Logger;
import org.starfishlab.starlight.StarlightCore;

public final class SLLogProvider implements LogProvider {

    @Override
    public Logger createLogger(String s) {
        return StarlightCore.createLogger(s);
    }

    @Override
    public Logger createLogger(ModuleContainer moduleContainer) {
        return StarlightCore.createLogger(moduleContainer.getReference().getSimpleName());
    }

    @Override
    public Logger createLogger(ServiceContainer serviceContainer) {
        return StarlightCore.createLogger(serviceContainer.getHandle().getSimpleName());
    }
}
