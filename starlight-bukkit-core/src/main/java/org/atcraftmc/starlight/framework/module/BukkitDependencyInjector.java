package org.atcraftmc.starlight.framework.module;
import org.atcraftmc.starlight.core.data.BanEntryService;
import org.starfishlab.starlight.data.WaypointService;
import org.atcraftmc.starlight.core.data.region.SimpleRegionService;
import org.atcraftmc.starlight.core.permission.PermissionService;
import org.starfishlab.starlight.core.JDBCService;
import org.starfishlab.starlight.data.jdbc.flex.FlexibleMapService;
import org.starfishlab.starlight.util.PluginDependencyInjector;
import org.bukkit.permissions.Permission;
import org.bukkit.plugin.Plugin;

public final class BukkitDependencyInjector extends PluginDependencyInjector {
    public void init() {
        registerInjector(Permission.class, (p, m) -> PermissionService.createPermissionObject(p[0]));
        registerInjector(Plugin.class, (p, m) -> m.owner(Plugin.class));

        registerInjector(SimpleRegionService.class, (a, m) -> {
            var service = new SimpleRegionService(a[1]);
            service.initService(JDBCService.dataSource(a[0]));
            return service;
        });
        registerInjector(WaypointService.class, (a, m) -> {
            var service = new WaypointService(a[1]);
            service.initService(JDBCService.dataSource(a[0]));
            return service;
        });
        registerInjector(BanEntryService.class, (a, m) -> {
            var service = new BanEntryService(a[1]);
            service.initService(JDBCService.dataSource(a[0]));
            return service;
        });
        registerInjector(FlexibleMapService.class, (a, m) -> {
            var service = new FlexibleMapService(a[1]);
            service.initService(JDBCService.dataSource(a[0]));
            return service;
        });
    }
}
