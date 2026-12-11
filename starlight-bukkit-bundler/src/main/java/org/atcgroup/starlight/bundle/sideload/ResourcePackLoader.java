package org.atcgroup.starlight.bundle.sideload;

import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.HttpChunkedInput;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.stream.ChunkedFile;
import me.gb2022.commons.file.FilePath;
import me.gb2022.commons.reflect.AutoRegister;
import me.gb2022.commons.reflect.method.MethodHandle;
import me.gb2022.commons.reflect.method.MethodHandleO4;
import me.gb2022.gluon.Registrations;
import me.gb2022.gluon.module.ApplicationModule;
import net.kyori.adventure.text.Component;
import org.atcgroup.starlight.bundle.sideload.resource.ResourcePackManager;
import org.atcgroup.starlight.bundle.sideload.resource.ResourcePackSourceInfo;
import org.atcraftmc.qlib.bukkit.QLib;
import org.atcraftmc.qlib.command.BukkitCommand;
import org.atcraftmc.qlib.command.execute.CommandExecution;
import org.starfishlab.starlight.SLPluginEnvironment;
import org.atcraftmc.starlight.Starlight;
import org.atcraftmc.starlight.api.event.PlayerReadyEvent;
import org.starfishlab.starlight.config.Configurations;
import org.atcraftmc.starlight.core.ComponentSerializer;
import org.atcraftmc.starlight.core.LocaleService;
import org.atcraftmc.starlight.core.command.CommandProvider;
import org.atcraftmc.starlight.core.command.ModuleCommand;
import org.atcraftmc.starlight.core.http.HttpHandler;
import org.atcraftmc.starlight.core.http.HttpResponses;
import org.atcraftmc.starlight.core.http.HttpService;
import org.atcraftmc.starlight.framework.module.BukkitAbstractModule;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;

import javax.imageio.ImageIO;
import java.io.RandomAccessFile;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

@ApplicationModule(id = "resource-pack-loader", description = "Serves resource packs to players via HTTP server")
@AutoRegister({Registrations.SERVER_EVENT})
@CommandProvider(ResourcePackLoader.GetResourceCommand.class)
public final class ResourcePackLoader extends BukkitAbstractModule implements HttpHandler {
    public static final MethodHandleO4<Player, Boolean, byte[], Component, String> SEND_RESOURCE_PACK = MethodHandle.select((c) -> {
        c.attempt(() -> Player.class.getMethod("setResourcePack", String.class, byte[].class, Component.class, boolean.class), (player, force, hash, prompt, url) -> player.setResourcePack(url, hash, prompt, force));
        c.attempt(() -> Player.class.getMethod("setResourcePack", String.class, byte[].class, String.class, boolean.class), (player, force, hash, prompt, url) -> player.setResourcePack(url, hash, ComponentSerializer.legacy(prompt), force));
    });
    private static final FilePath PATH = SLPluginEnvironment.getPathManager()
                                                            .getCurrentPluginFolder()
                                                            .append("assets")
                                                            .append("resource-packs");
    private final ResourcePackManager resourcePackManager = new ResourcePackManager(PATH);
    private final Map<String, Component> prompts = new HashMap<>();
    private boolean enforceResourcePack = false;
    private String downloadEndpoint = "__DEFAULT__";

    @Override
    public void enable() throws Exception {
        if (this.resourcePackManager.isEmpty()) {
            return;
        }

        var server = HttpService.instance();

        if (server.isEmpty()) {
            ResourcePackManager.LOGGER.warn("Fail to mount HTTP endpoint. (ignorable if not self-hosting)");
        } else {
            server.get().addHandler("/resource-pack", this);
        }

        var config = Configurations.standalone("resource-pack");

        var desc = Objects.requireNonNull(config.getConfigurationSection("pack-description"));
        var line1 = desc.getString("line-1");
        var line2 = desc.getString("line-2");
        var packDescription = line1 + "\\n" + line2;

        this.prompts.clear();
        var prompt = Objects.requireNonNull(config.getConfigurationSection("prompt"));
        for (var key : prompt.getKeys(false)) {
            var s = QLib.textEngine().renderString(prompt.getString(key));
            this.prompts.put(key, QLib.textBuilder().buildComponent(s));
        }

        this.enforceResourcePack = config.getBoolean("enforce");
        this.downloadEndpoint = config.getString("download-endpoint");

        var packPNG = ImageIO.read(Configurations.file("motd.png", false));
        this.resourcePackManager.update(QLib.textEngine().renderString(packDescription), packPNG);
    }

    @Override
    public void disable() throws Exception {
        super.disable();
    }

    @EventHandler
    public void onPlayerJoin(PlayerReadyEvent event) {
        if (this.resourcePackManager.isEmpty()) {
            return;
        }

        sendResourcePack(event.getPlayer());
    }

    public void sendResourcePack(Player player) {
        try {
            var lang = LocaleService.locale(player).minecraft();
            var prompt = Component.text("").asComponent();

            if (this.prompts.containsKey(lang)) {
                prompt = this.prompts.get(lang);
            } else {
                if (lang.startsWith("zh")) {
                    prompt = this.prompts.get("zh_cn");
                } else {
                    prompt = this.prompts.get("en_us");
                }
            }

            var sha = ResourcePackSourceInfo.fileSHA1Raw(this.resourcePackManager.getCompiledFile());
            var uri = this.downloadEndpoint;

            if (Objects.equals(uri, "__DEFAULT__")) {
                uri = HttpService.instance().orElseThrow().getExternAccessEndpoint() + "/resource-pack";
            }

            SEND_RESOURCE_PACK.invoke(player, this.enforceResourcePack, sha, prompt, uri);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void request(FullHttpRequest request, ChannelHandlerContext ctx) {
        var file = this.resourcePackManager.getCompiledFile();

        if (!file.exists() || file.length() == 0) {
            HttpResponses.error(ctx, HttpResponseStatus.INTERNAL_SERVER_ERROR);

            return;
        }

        try (var raf = new RandomAccessFile(file, "r")) {
            HttpResponses.header(ctx, raf.length(), (h) -> {
                h.set(HttpHeaderNames.CONTENT_TYPE, "application/zip");
                h.set(HttpHeaderNames.USER_AGENT, "starlight::" + Starlight.instance().getInstanceUUID());
                h.set(HttpHeaderNames.ACCEPT_RANGES, "none");
                h.set(HttpHeaderNames.CONNECTION, "close");
            });

            ctx.writeAndFlush(new HttpChunkedInput(new ChunkedFile(raf))).sync();

            HttpResponses.end(ctx);
        } catch (Exception e) {
            HttpResponses.error(ctx, HttpResponseStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @BukkitCommand(name = "get-resource")
    public static final class GetResourceCommand extends ModuleCommand<ResourcePackLoader> {
        @Override
        public void execute(CommandExecution context) {
            this.getModule().sendResourcePack(context.requireSenderAsPlayer());
        }
    }
}
