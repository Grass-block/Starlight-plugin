package org.starfishlab.starlight;

import me.gb2022.gluon.ModularApplicationContext;
import org.apache.logging.log4j.Logger;
import org.atcraftmc.qlib.QLibContext;
import org.starfishlab.starlight.config.PathManager;
import org.starfishlab.starlight.framework.CloudCommandManager;
import org.starfishlab.starlight.mpl.MPLManager;
import org.starfishlab.starlight.util.ForwardingLogger;
import org.starfishlab.starlight.util.dependency.LibraryManager;

/**
 * <h3>This SHIT could work... Wait WTF how does it worked???</h3>
 * ——GrassBlock2022, Main developer<br><br>
 *
 * <h3>这坨大的可算跑起来了... 等会我*它怎么跑起来的???</h3>
 * ——GrassBlock2022, 主开发者
 */
public abstract class StarlightCore {
    public static final Logger LOGGER = createLogger("Core");
    public static StarlightCore INSTANCE;

    private final MPLManager MPLManager = new MPLManager();
    private final CloudCommandManager cloudCommandManager = createCommandManager();
    private final ModularApplicationContext gluonContext = createApplicationContext();
    private final QLibContext qLibContext = createQLibContext();
    private final PathManager pathManager = createPathManager();
    private final LibraryManager libraryManager;

    public static <C extends StarlightCore> C instance(Class<C> clazz) {
        return clazz.cast(INSTANCE);
    }

    public static Logger createLogger(String id) {
        return ForwardingLogger.prefixed(LOGGER, id);
    }


    public StarlightCore(LibraryManager libraryManager) {
        this.libraryManager = libraryManager;
        INSTANCE = this;
    }

    public final <C extends StarlightCore> C as(Class<C> type) {
        return type.cast(this);
    }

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


    //================================================
    //  Access
    //================================================
    public final MPLManager getApiHolder() {
        return MPLManager;
    }

    public final CloudCommandManager getCommandManager() {
        return cloudCommandManager;
    }

    public final ModularApplicationContext getGluonContext() {
        return gluonContext;
    }

    public final QLibContext getQLibContext() {
        return qLibContext;
    }

    public final PathManager getPathManager() {
        return pathManager;
    }

    public final LibraryManager getLibraryManager() {
        return libraryManager;
    }

    //================================================
    //  Initialization
    //================================================
    public abstract PathManager createPathManager();

    public abstract CloudCommandManager createCommandManager();

    public abstract ModularApplicationContext createApplicationContext();

    public abstract QLibContext createQLibContext();
}
