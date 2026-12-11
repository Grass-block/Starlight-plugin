package org.starfishlab.starlight.bundle;

import me.gb2022.gluon.pack.ApplicationPackage;
import org.starfishlab.starlight.SLPluginEnvironment;
import org.starfishlab.starlight.framework.SLPluginHandle;
import org.starfishlab.starlight.util.ProductMetadata;
import org.starfishlab.starlight.util.dependency.LibraryManager;

import java.io.File;
import java.util.HashSet;
import java.util.Set;

public final class BundledPluginContainer implements SLPluginHandle {
    private final String id;
    private final Class<?>[] handles;
    private final ProductMetadata metadata;
    private final Set<ApplicationPackage> packages = new HashSet<>();

    public BundledPluginContainer(String id, Class<?>... handles) {
        this.id = id;
        this.handles = handles;
        this.metadata = ProductMetadata.createFromResource(this);
    }

    public void enable() {
        LibraryManager.prepareEnvironment(SLPluginEnvironment.getLibraryManager(), this);
        for (var handle : this.handles) {
            this.packages.addAll(SLPluginEnvironment.getContext().registerPackage(this, handle));
        }
    }

    public void disable() {
        for (var pkg : this.packages) {
            SLPluginEnvironment.getContext().getPackageManager().removePackage(pkg.meta().id());
        }
    }

    @Override
    public ClassLoader classLoader() {
        return SLPluginEnvironment.getPlugin().classLoader();
    }

    @Override
    public File getFile() {
        return SLPluginEnvironment.getPlugin().getFile();
    }

    @Override
    public ProductMetadata getMetadata() {
        return this.metadata;
    }

    @Override
    public LibraryManager getLibraryManager() {
        return SLPluginEnvironment.getPlugin().getLibraryManager();
    }

    @Override
    public String name() {
        return this.id;
    }

    public Class<?>[] getHandles() {
        return this.handles;
    }

    @Override
    public int hashCode() {
        return this.id.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof BundledPluginContainer container)) {
            return false;
        }

        return container.id.equals(this.id);
    }
}