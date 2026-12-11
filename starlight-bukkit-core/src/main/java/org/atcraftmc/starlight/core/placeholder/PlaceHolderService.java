package org.atcraftmc.starlight.core.placeholder;

import me.gb2022.gluon.service.ApplicationService;
import me.gb2022.gluon.service.Service;
import me.gb2022.gluon.service.ServiceInject;
import org.atcraftmc.qlib.texts.placeholder.GloballyPlaceHolder;
import org.atcraftmc.qlib.texts.placeholder.ObjectivePlaceHolder;
import org.atcraftmc.qlib.texts.placeholder.PlaceHolder;
import org.atcraftmc.qlib.texts.placeholder.StringExtraction;
import org.starfishlab.starlight.util.PlaceHolders;
import org.starfishlab.starlight.util.GlobalVars;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

@ApplicationService(id = "place-holder")
public interface PlaceHolderService extends Service {
    StringExtraction PATTERN = new StringExtraction(Pattern.compile("\\{#(.*?)}"), 2, 1);
    GlobalVars EXTERNAL_VARS = new GlobalVars();

    ObjectivePlaceHolder<Player> PLAYER = BukkitPlaceHolders.player();
    GloballyPlaceHolder GLOBAL_VAR = new GloballyPlaceHolder();
    GloballyPlaceHolder SERVER = BukkitPlaceHolders.server();
    GloballyPlaceHolder TEXT_STYLE = PlaceHolders.chat();

    PAPIWrapper PAPI_WRAPPER = PAPIWrapper.getInstance();

    @ServiceInject
    static void start() {
        reloadExternal();
    }

    static void reloadExternal() {
        GLOBAL_VAR.clear();

        Map<String, String> map = EXTERNAL_VARS.loadMap();

        for (String key : map.keySet()) {
            var s = map.get(key);

            if (Objects.equals(key, "var")) {
                s = s.replace("%s", "{}");
            }

            GLOBAL_VAR.register(key, s);
        }
    }

    static String format(String input) {
        return PAPI_WRAPPER.handle(PlaceHolder.format(PATTERN, input, GLOBAL_VAR, SERVER, TEXT_STYLE));
    }

    static String formatPlayer(Player player, String input) {
        return PAPI_WRAPPER.handlerPlayer(player, PlaceHolder.formatObjective(PATTERN, player, input, PLAYER));
    }

    static String format(String s, GloballyPlaceHolder... placeHolders) {
        return PAPI_WRAPPER.handle(PlaceHolder.format(PATTERN, s, placeHolders));
    }
}
