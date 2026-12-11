package org.starfishlab.starlight;

import me.gb2022.gluon.ModularApplicationContext;
import org.apache.logging.log4j.Logger;
import org.atcraftmc.qlib.QLibContext;
import org.starfishlab.starlight.config.PathManager;
import org.starfishlab.starlight.framework.CloudCommandManager;
import org.starfishlab.starlight.mpl.MPLManager;

public abstract class StarlightCore {
    public static final Logger LOGGER = SLPluginEnvironment.createLogger("Core");
    public static StarlightCore INSTANCE;

    private final MPLManager MPLManager = new MPLManager();
    private final CloudCommandManager cloudCommandManager = createCommandManager();
    private final ModularApplicationContext gluonContext = createApplicationContext();
    private final QLibContext qLibContext = createQLibContext();
    private final PathManager pathManager = createPathManager();

    public StarlightCore() {
        INSTANCE = this;
    }

    public final <C extends StarlightCore> C as(Class<C> type) {
        return type.cast(this);
    }

    public abstract PathManager createPathManager();

    public abstract CloudCommandManager createCommandManager();

    public abstract ModularApplicationContext createApplicationContext();

    public abstract QLibContext createQLibContext();


    public void init() {
        this.gluonContext.initialize();
        this.qLibContext.init();
    }

    public void close() {
        try {
            LOGGER.error("An error occurred while closing Gluon ApplicationContext: ");
            this.gluonContext.shutdown();
        } catch (Exception e) {
            LOGGER.catching(e);
        }
        try {
            this.qLibContext.close();
        } catch (Exception e) {
            LOGGER.error("An error occurred while closing QLibContext: ");
            LOGGER.catching(e);
        }
    }


    public final MPLManager getApiHolder() {
        return MPLManager;
    }

    public final CloudCommandManager getCommandManager() {
        return cloudCommandManager;
    }

    public final ModularApplicationContext getGluonContext() {
        return gluonContext;
    }

    public final QLibContext getqLibContext() {
        return qLibContext;
    }

    public final PathManager getPathManager() {
        return pathManager;
    }
}
