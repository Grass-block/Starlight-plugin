package org.atcraftmc.starlight.core;

import com.sk89q.worldedit.IncompleteRegionException;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.command.tool.SelectionWand;
import com.sk89q.worldedit.event.extent.EditSessionEvent;
import com.sk89q.worldedit.event.platform.BlockInteractEvent;
import com.sk89q.worldedit.event.platform.CommandEvent;
import com.sk89q.worldedit.event.platform.PlayerInputEvent;
import com.sk89q.worldedit.extent.NullExtent;
import com.sk89q.worldedit.util.HandSide;
import com.sk89q.worldedit.util.eventbus.Subscribe;
import me.gb2022.commons.compatibility.APIIncompatibleException;
import me.gb2022.gluon.service.ApplicationService;
import me.gb2022.gluon.service.ServiceHolder;
import me.gb2022.gluon.service.ServiceInject;
import me.gb2022.gluon.service.ServiceProvider;
import org.atcraftmc.starlight.api.event.worldedit.WEAction;
import org.atcraftmc.starlight.api.event.worldedit.WESessionEditEvent;
import org.atcraftmc.starlight.api.event.worldedit.WESessionPreEditEvent;
import org.atcraftmc.starlight.api.event.worldedit.WESessionSelectEvent;
import org.atcraftmc.starlight.core.data.region.Region;
import org.atcraftmc.starlight.core.platform.BukkitUtil;
import org.atcraftmc.starlight.core.platform.BukkitCompatibility;
import org.atcraftmc.starlight.framework.service.BukkitService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.joml.Vector3d;
import org.starfishlab.starlight.util.Compatibility;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@ApplicationService(id = "we-session-track")
public interface WESessionTrackService extends BukkitService {
    @ServiceInject
    ServiceHolder<WESessionTrackService> INSTANCE = new ServiceHolder<>();

    static Region getRegion(Player p) {
        return INSTANCE.get().getPlayerRegion(p);
    }

    static Region getRegionNatively(Player p) {
        return INSTANCE.get().getPlayerRegionNatively(p);
    }

    static WEAction getLatestAction(Player player) {
        return INSTANCE.get().getPlayerLatestAction(player);
    }


    @ServiceProvider
    static WESessionTrackService create() {
        return new ServiceImplementation();
    }

    Region getPlayerRegion(Player p);

    Region getPlayerRegionNatively(Player p);

    WEAction getPlayerLatestAction(Player p);

    final class ServiceImplementation implements WESessionTrackService, Listener {
        private final Map<UUID, Region> regions = new HashMap<>();
        private final Map<UUID, WEAction> latestActions = new HashMap<>();

        //lifetime
        @Override
        public void enable() {
            WorldEdit.getInstance().getEventBus().register(this);
            BukkitUtil.registerEventListener(this);
        }

        @Override
        public void disable() {
            WorldEdit.getInstance().getEventBus().unregister(this);
            BukkitUtil.unregisterEventListener(this);
        }

        @Override
        public void checkCompatibility() throws APIIncompatibleException {
            BukkitCompatibility.requirePlugin("WorldEdit");
            Compatibility.requireClass(() -> Class.forName("com.sk89q.worldedit.util.HandSide"));
        }

        //api impl
        @Override
        public Region getPlayerRegion(Player p) {
            if (!this.regions.containsKey(p.getUniqueId()) || this.regions.get(p.getUniqueId()) == null) {
                this.regions.put(p.getUniqueId(), getPlayerRegionNatively(p));
            }

            return regions.get(p.getUniqueId());
        }

        @Override
        public WEAction getPlayerLatestAction(Player p) {
            return this.latestActions.get(p.getUniqueId());
        }

        @Override
        public Region getPlayerRegionNatively(Player p) {
            var player = BukkitAdapter.adapt(p);
            var world = BukkitAdapter.adapt(p.getWorld());

            try {
                var r = WorldEdit.getInstance().getSessionManager().get(player).getSelection(world);

                var x0 = r.getMinimumPoint().getBlockX();
                var y0 = r.getMinimumPoint().getBlockY();
                var z0 = r.getMinimumPoint().getBlockZ();
                var x1 = r.getMaximumPoint().getBlockX();
                var y1 = r.getMaximumPoint().getBlockY();
                var z1 = r.getMaximumPoint().getBlockZ();

                return new Region(p.getWorld().getName(), new Vector3d(x0, y0, z0), new Vector3d(x1, y1, z1));

            } catch (IncompleteRegionException e) {
                return null;
            }
        }

        //WorldEdit event handle
        @Subscribe(priority = com.sk89q.worldedit.util.eventbus.EventHandler.Priority.VERY_LATE)
        public void handleInput(PlayerInputEvent event) {
            var p = event.getPlayer();
            var session = WorldEdit.getInstance().getSessionManager().get(p);
            if (!(session.getTool(p.getItemInHand(HandSide.MAIN_HAND).getType()) instanceof SelectionWand)) {
                return;
            }

            event.setCancelled(true);
        }

        @Subscribe(priority = com.sk89q.worldedit.util.eventbus.EventHandler.Priority.VERY_LATE)
        public void handleBlockInput(BlockInteractEvent event) {
            if (!(event.getCause() instanceof com.sk89q.worldedit.entity.Player p)) {
                return;
            }
            var session = WorldEdit.getInstance().getSessionManager().get(p);
            if (!(session.getTool(p.getItemInHand(HandSide.MAIN_HAND).getType()) instanceof SelectionWand)) {
                return;
            }

            handleWEEvent(p);
        }

        @Subscribe(priority = com.sk89q.worldedit.util.eventbus.EventHandler.Priority.VERY_LATE)
        public void handleCommand(CommandEvent event) {
            if (!(event.getActor() instanceof com.sk89q.worldedit.entity.Player p)) {
                return;
            }

            var b1 = event.getArguments().startsWith("//pos1");
            var b2 = event.getArguments().startsWith("//pos2");
            var b11 = event.getArguments().startsWith("//hpos1");
            var b12 = event.getArguments().startsWith("//hpos2");

            if (b1 || b2 || b11 || b12) {
                handleWEEvent(p);
            }
        }

        @Subscribe(priority = com.sk89q.worldedit.util.eventbus.EventHandler.Priority.VERY_EARLY)
        public void onSessionEdit(EditSessionEvent event) {
            if (event.getActor() == null) {
                return;
            }

            var player = Bukkit.getPlayer(event.getActor().getUniqueId());

            if (player == null) {
                return;
            }

            var e1 = new WESessionPreEditEvent(player, getPlayerRegion(player), event.getStage());
            Bukkit.getPluginManager().callEvent(e1);
            if (e1.isCancelled()) {
                event.setExtent(new NullExtent());
                return;
            }

            var evt = new WESessionEditEvent(player, event.getExtent());
            Bukkit.getPluginManager().callEvent(evt);
            event.setExtent(evt.getMask());
        }

        private void handleWEEvent(com.sk89q.worldedit.entity.Player p) {
            var player1 = BukkitAdapter.adapt(p);
            var session1 = WorldEdit.getInstance().getSessionManager().get(p);
            var world = p.getWorld();
            try {
                var region = session1.getSelection(world);
                var p1 = BukkitAdapter.adapt(player1.getWorld(), region.getBoundingBox().getMinimumPoint());
                var p2 = BukkitAdapter.adapt(player1.getWorld(), region.getBoundingBox().getMaximumPoint());

                var jp1 = new Vector3d(p1.getX(), p1.getY(), p1.getZ());
                var jp2 = new Vector3d(p2.getX(), p2.getY(), p2.getZ());

                var r = new Region(world.getName(), jp1, jp2);

                this.regions.put(player1.getUniqueId(), r);
            } catch (IncompleteRegionException ignored) {
            }

            var player = Bukkit.getPlayer(p.getUniqueId());

            if (player == null) {
                return;
            }

            var evt = new WESessionSelectEvent(player, getPlayerRegion(player));

            Bukkit.getPluginManager().callEvent(evt);
        }

        @EventHandler
        public void onPlayerCommand(PlayerCommandPreprocessEvent e) {
            if (e.getMessage().startsWith("//stack") || e.getMessage().startsWith("/worldedit:/stack")) {
                this.latestActions.put(e.getPlayer().getUniqueId(), WEAction.STACK);
                return;
            }
            if (e.getMessage().startsWith("//paste") || e.getMessage().startsWith("/worldedit:/paste")) {
                this.latestActions.put(e.getPlayer().getUniqueId(), WEAction.PASTE);
                return;
            }
            if (e.getMessage().startsWith("//set") || e.getMessage().startsWith("/worldedit:/set")) {
                this.latestActions.put(e.getPlayer().getUniqueId(), WEAction.FILL);
                return;
            }
            this.latestActions.put(e.getPlayer().getUniqueId(), WEAction.OTHER);
        }
    }
}
