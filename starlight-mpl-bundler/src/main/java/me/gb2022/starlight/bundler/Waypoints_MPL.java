package me.gb2022.starlight.bundler;

import me.gb2022.commons.nbt.NBTTagCompound;
import me.gb2022.commons.reflect.Inject;
import me.gb2022.gluon.module.ApplicationModule;
import org.apache.logging.log4j.Logger;
import org.atcraftmc.qlib.language.LanguageEntry;
import org.atcraftmc.qlib.language.LanguageItem;
import org.starfishlab.starlight.framework.SLAbstractModule;
import org.starfishlab.starlight.util.ConfigAccessor;
import org.starfishlab.starlight.api.PluginMessages;
import org.starfishlab.starlight.api.PluginStorage;
import org.starfishlab.starlight.data.Waypoint;
import org.starfishlab.starlight.data.WaypointService;
import org.starfishlab.starlight.mpl.APIEnvironment;
import org.starfishlab.starlight.mpl.MPLManager;
import org.starfishlab.starlight.mpl.CompositionRequired;
import org.starfishlab.starlight.mpl.WireAPI;
import org.starfishlab.starlight.mpl.api.PermissionAPI;
import org.starfishlab.starlight.mpl.api.ActorHandle;
import org.starfishlab.starlight.mpl.api.PlayerLocationAPI;
import org.starfishlab.starlight.mpl.api.PlayerSoundAPI;

import java.sql.SQLException;
import java.util.Set;
import java.util.UUID;

@ApplicationModule(id = "waypoints")
@CompositionRequired
public final class Waypoints_MPL extends SLAbstractModule {
    @WireAPI
    private PlayerLocationAPI locationAPI;

    @WireAPI
    private PlayerSoundAPI soundAPI;

    @WireAPI
    private PermissionAPI permissionAPI;

    @Inject
    private LanguageEntry language;

    @Inject
    private Logger logger;

    @Inject("-starlight.waypoint.public")
    private PermissionAPI.Permission editPublicPermission;

    @Inject("-starlight.waypoint.bypass")
    private PermissionAPI.Permission bypassAddLimitPermission;

    @Inject("-starlight.waypoint.admin")
    private PermissionAPI.Permission adminPermission;

    @Inject("tip")
    private LanguageItem tip;

    @Inject("tip-home")
    private LanguageItem tipHome;

    @Inject("starlight:default/sl_waypoints")
    private WaypointService service;


    @Override
    public void enable() throws Exception {
        PluginStorage.set(PluginMessages.CHAT_ANNOUNCE_TIP_PICK, (s) -> s.add(this.tip));

        if (ConfigAccessor.getBool(this.config(), "home")) {
            //StarlightCommandManager.getInstance().register(this.setHomeCommand);
            //StarlightCommandManager.getInstance().register(this.warpHomeCommand);

            PluginStorage.set(PluginMessages.CHAT_ANNOUNCE_TIP_PICK, (s) -> s.add(this.tipHome));
        }

        if (MPLManager.environment() == APIEnvironment.BUKKIT) {
            QuarkDataImporter.registerModuleDataHandler("starlight:waypoints", QuarkDataImporter.WAYPOINT_DATA, (tag) -> {
                var u0 = QuarkDataImporter.IMPORT_DATA_IDENTITY;
                importWaypoint(u0, tag, true);
            });

            QuarkDataImporter.registerPlayerDataHandler("starlight:waypoints", (uuid, nbt) -> {
                if (!nbt.hasKey("waypoint")) {
                    return;
                }
                importWaypoint(uuid, nbt.getCompoundTag("waypoint"), false);
            });
        }
    }

    private void importWaypoint(UUID owner, NBTTagCompound dom, boolean pub) {
        for (var id : dom.getTagMap().keySet()) {
            var d = dom.getCompoundTag(id);

            try {
                if (this.service.existName(id)) {
                    this.logger.warn("skipped data import for waypoint {} in player data {} - exist.", id, owner);
                    return;
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }

            var wp = new Waypoint(
                    UUID.randomUUID(),
                    id,
                    d.getString("world"),
                    d.getDouble("x"),
                    d.getDouble("y"),
                    d.getDouble("z"),
                    d.getFloat("yaw"),
                    d.getFloat("pitch"),
                    owner,
                    Set.of()
            );

            if (pub) {
                wp.setAllowed(Set.of("all"));
            }

            try {
                this.service.add(wp);
                this.logger.info("imported waypoint {} for {}.", wp.getName(), owner);
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public void attemptTeleport(ActorHandle player, String name) {
        try {
            if (!this.service.existName(name)) {
                this.language.item("not-exist").send(player.audience(), name);
                return;
            }

            var b1 = !this.service.hasAccess(player.getUniqueId(), name);
            var b2 = !this.permissionAPI.testPermission(player, this.adminPermission);

            if (b1 && b2) {
                this.language.item("no-access").send(player.audience(), name);
                return;
            }

            var wp = this.service.byName(name).orElseThrow();
            var location = new PlayerLocationAPI.Location(wp.getWorld(), wp.getX(), wp.getY(), wp.getZ());

            location.setYaw(wp.getYaw());
            location.setPitch(wp.getPitch());

            this.locationAPI.teleport(player, location).thenAccept((b) -> {
                this.soundAPI.play(player, PlayerSoundAPI.Sound.ENTITY_ENDERMAN_TELEPORT);
                this.language.item("tp-success").send(player.audience(), name);
            });

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void disable() throws Exception {
        PluginStorage.set(PluginMessages.CHAT_ANNOUNCE_TIP_PICK, (s) -> s.remove(this.tip));

        if (ConfigAccessor.getBool(this.config(), "home")) {
            //StarlightCommandManager.getInstance().unregister(this.setHomeCommand);
            //StarlightCommandManager.getInstance().unregister(this.warpHomeCommand);

            PluginStorage.set(PluginMessages.CHAT_ANNOUNCE_TIP_PICK, (s) -> s.remove(this.tipHome));
        }
    }
}
