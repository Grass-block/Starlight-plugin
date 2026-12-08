package me.gb2022.starlight.bundler;

import me.gb2022.commons.reflect.Inject;
import me.gb2022.gluon.module.ApplicationModule;
import net.kyori.adventure.text.Component;
import org.atcraftmc.qlib.language.LanguageEntry;
import org.atcraftmc.starlight.config.ConfigDataModel;
import org.atcraftmc.starlight.config.Configurations;
import org.atcraftmc.starlight.framework.SLAbstractModule;
import org.bukkit.configuration.file.YamlConfiguration;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.List;

@ApplicationModule(id = "custom-motd", version = "1.0.2", description = "Customizes server's MOTD")
public final class CustomMotd_MPL extends SLAbstractModule {
    private BufferedImage serverIcon;
    private YamlConfiguration setting;

    @Inject
    private LanguageEntry language;

    @Override
    public void enable() {
        this.refreshIcon();
        this.refreshText();
    }

    private void refreshText() {
        try (var i = new FileInputStream(Configurations.file("motd.yml", false))) {
            this.setting = YamlConfiguration.loadConfiguration(new InputStreamReader(i));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void refreshIcon() {
        var file = Configurations.file("motd.yml", false);

        try {
            this.serverIcon = ImageIO.read(file);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public Component getMessage() {
        return QLib.textBuilder().buildComponent(ConfigDataModel.motd(this.setting));
    }

    public BufferedImage getServerIcon() {
        return serverIcon;
    }
}