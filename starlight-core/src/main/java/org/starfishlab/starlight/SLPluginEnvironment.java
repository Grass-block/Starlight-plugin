package org.starfishlab.starlight;

import me.gb2022.gluon.ModularApplicationContext;
import org.starfishlab.starlight.mpl.MPLManager;
import org.starfishlab.starlight.config.PathManager;
import org.starfishlab.starlight.framework.PluginApplication;
import org.starfishlab.starlight.framework.SLPluginHandle;
import org.starfishlab.starlight.util.dependency.LibraryManager;

public final class SLPluginEnvironment {
    public static MPLManager MPL_MANAGER = new MPLManager();

    private static PluginApplication application;
    private static SLPluginHandle plugin;
    private static PathManager pathManager;
    private static ModularApplicationContext context;
    private static String pluginId;

    private static boolean debug = false;

    public static void init(ModularApplicationContext c, PluginApplication p, PathManager fm) {
        application = p;
        pluginId = p.id();
        pathManager = fm;
        context = c;
    }

    public static <I> I returnSafely(I object) {
        if (object == null) {
            throw new RuntimeException("Plugin environment is not initialized!");
        }

        return object;
    }

    public static String getPluginId() {
        return returnSafely(pluginId);
    }

    public static PluginApplication getApplication() {
        return returnSafely(application);
    }

    public static SLPluginHandle getPlugin() {
        return returnSafely(plugin);
    }

    public static ModularApplicationContext getContext() {
        return context;
    }



    //runtime handle
    public static PathManager getPathManager() {
        return returnSafely(pathManager);
    }

    public static LibraryManager getLibraryManager() {
        return plugin.getLibraryManager();
    }




    public static boolean isDebug() {
        return debug;
    }

    public static void setDebug(boolean d) {
        debug = d;
    }

    public static void init(ModularApplicationContext context, PluginApplication application) {
        SLPluginEnvironment.context = context;
        SLPluginEnvironment.application = application;
        pluginId = application.id();
    }

    public static void init(SLPluginHandle plugin, PathManager pathManager) {
        SLPluginEnvironment.plugin = plugin;
        SLPluginEnvironment.pathManager = pathManager;
    }
}
