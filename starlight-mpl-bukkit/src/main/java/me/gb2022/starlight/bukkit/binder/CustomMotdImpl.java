package me.gb2022.starlight.bukkit.binder;

/*
import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.wrappers.WrappedChatComponent;
import com.comphenix.protocol.wrappers.WrappedServerPing;
import me.gb2022.commons.compatibility.APIIncompatibleException;
import me.gb2022.commons.reflect.AutoRegister;
import me.gb2022.gluon.Registrations;
import org.atcgroup.starlight.bundle.display.CustomMotd_MPL;
import org.atcraftmc.qlib.bukkit.ComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerListPingEvent;
import me.gb2022.starlight.bukkit.StarlightBukkitLoader;
import me.gb2022.starlight.mpl.Composition;
import me.gb2022.starlight.mpl.CompositionInject;
import me.gb2022.starlight.mpl.CompositionLifecycle;
import me.gb2022.starlight.util.Compatibility;

@Composition(target = CustomMotd_MPL.class)
@AutoRegister(Registrations.SERVER_EVENT)
public final class CustomMotdImpl implements Listener {

    @CompositionInject
    private CustomMotd_MPL handle;

    @EventHandler
    public void onPing(ServerListPingEvent e) {
        try {
            e.motd(this.handle.getMessage());
        } catch (Error ex) {
            e.setMotd(this.handle.getMessage().toString());
        }

        var image = this.handle.getServerIcon();

        if(image != null) {
            try {
                e.setServerIcon(Bukkit.loadServerIcon(image));
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        }
    }

    @Composition(target = CustomMotd_MPL.class)
    public static final class PLibAttachment implements CompositionLifecycle {
        private PacketAdapter handler;

        @CompositionInject
        private CustomMotd_MPL handle;

        @Override
        public void checkCompatibility() throws APIIncompatibleException {
            Compatibility.requireClass(() -> Class.forName("com.comphenix.protocol.ProtocolLibrary"));
        }

        @Override
        public void enable() {
            this.handler = new PacketAdapter(StarlightBukkitLoader.instance(), PacketType.Status.Server.OUT_SERVER_INFO) {
                @Override
                public void onPacketSending(PacketEvent e) {
                    WrappedServerPing ping = e.getPacket().getServerPings().read(0);
                    ping.setMotD(WrappedChatComponent.fromJson(ComponentSerializer.json(handle.getMessage())));
                }
            };
            ProtocolLibrary.getProtocolManager().addPacketListener(this.handler);
        }

        @Override
        public void disable() {
            ProtocolLibrary.getProtocolManager().removePacketListener(this.handler);
        }
    }
}


 */