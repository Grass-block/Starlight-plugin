package me.gb2022.starlight;

import me.gb2022.gluon.ModularApplicationContext;
import me.gb2022.starlight.mpl.MPLManager;

public final class StarlightMPLCore {
    private final MPLManager MPLManager = new MPLManager();
    //private final ModularApplicationContext gluonContext = ModularApplicationContext.builder().build();

    public MPLManager getApiHolder() {
        return MPLManager;
    }

    //public ModularApplicationContext getGluonContext() {
        //return gluonContext;
    //}



}
