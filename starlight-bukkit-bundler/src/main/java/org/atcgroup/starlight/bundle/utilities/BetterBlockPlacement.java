package org.atcgroup.starlight.bundle.utilities;

import me.gb2022.commons.jdbc.document.DocumentField;
import me.gb2022.commons.reflect.AutoRegister;
import me.gb2022.commons.reflect.Inject;
import me.gb2022.gluon.Registrations;
import me.gb2022.gluon.module.ApplicationModule;
import org.atcraftmc.qlib.bukkit.QLib;
import org.atcraftmc.qlib.command.BukkitCommand;
import org.atcraftmc.qlib.command.execute.CommandExecution;
import org.atcraftmc.qlib.command.execute.CommandSuggestion;
import org.atcraftmc.qlib.language.LanguageItem;
import org.atcraftmc.starlight.core.command.CommandProvider;
import org.atcraftmc.starlight.core.command.ModuleCommand;
import org.atcraftmc.starlight.framework.module.BukkitAbstractModule;
import org.bukkit.Bukkit;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.starfishlab.starlight.api.PluginMessages;
import org.starfishlab.starlight.api.PluginStorage;
import org.starfishlab.starlight.data.jdbc.JDBCData;

@ApplicationModule(id = "better-block-placing")
@AutoRegister(Registrations.SERVER_EVENT)
@CommandProvider(BetterBlockPlacement.BlockPlaceCommand.class)
public final class BetterBlockPlacement extends BukkitAbstractModule {
    public static final DocumentField<Boolean> REVERT_FACE = DocumentField.bool("block-place-reverse-face", true);
    public static final DocumentField<Boolean> PLACE_PHANTOM = DocumentField.bool("block-place-phantom", true);

    @Inject("tip")
    private LanguageItem tip;

    @Override
    public void enable() {
        PluginStorage.set(PluginMessages.CHAT_ANNOUNCE_TIP_PICK, (tips) -> tips.add(this.tip));
    }

    @Override
    public void disable() {
        PluginStorage.set(PluginMessages.CHAT_ANNOUNCE_TIP_PICK, (tips) -> tips.remove(this.tip));
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        if (!event.getPlayer().isSneaking()) {
            return;
        }

        var data = JDBCData.PLAYER_LOCAL.get(event.getPlayer().getUniqueId());

        var block = event.getBlockPlaced();
        if (REVERT_FACE.get(data) && block.getBlockData() instanceof Directional directional) {
            var opposite = directional.getFacing().getOppositeFace();
            if (directional.getFaces().contains(opposite)) {
                directional.setFacing(opposite);
                block.setBlockData(directional, false);
            }
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR) {
            return;
        }

        var data = JDBCData.PLAYER_LOCAL.get(event.getPlayer().getUniqueId());
        var stack = event.getPlayer().getInventory().getItemInMainHand();

        if (!PLACE_PHANTOM.get(data) || stack.isEmpty() || stack.getType().isAir()) {
            return;
        }

        var eye = event.getPlayer().getEyeLocation();
        var direction = eye.getDirection().normalize();
        var destination = eye.clone().add(direction.multiply(1.75));
        var target = destination.getBlock();

        phantomPlace(event.getPlayer(), target, stack);
    }

    @BukkitCommand(name = "block-place", permission = "+starlight.client.block-place")
    public static final class BlockPlaceCommand extends ModuleCommand<BetterBlockPlacement> {
        private static final String REVERSE_FACE = "reverse-face";
        private static final String PHANTOM = "phantom";

        @Override
        public void suggest(CommandSuggestion suggestion) {
            suggestion.suggest(0, REVERSE_FACE, PHANTOM);
        }

        @Override
        public void execute(CommandExecution context) {
            var player = context.requireSenderAsPlayer();
            var feature = context.requireEnum(0, REVERSE_FACE, PHANTOM);
            var setting = REVERSE_FACE.equals(feature) ? REVERT_FACE : PLACE_PHANTOM;
            var data = JDBCData.PLAYER_LOCAL.get(player.getUniqueId());
            var enabled = !setting.get(data);

            setting.set(data, enabled);
            getLanguage().item(feature + (enabled ? "-enabled" : "-disabled")).send(QLib.audience(player));
        }
    }

    public static boolean phantomPlace(Player player, Block target, ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return false;
        }

        BlockData newData;

        try {
            newData = Bukkit.createBlockData(item.getType());
        } catch (IllegalArgumentException exception) {
            return false;
        }

        // 计算朝向：以玩家视线方向作为基础方向
        if (newData instanceof Directional directional) {
            if (directional.getFaces().contains(getPlacementFacing(player))) {
                directional.setFacing(getPlacementFacing(player));
            }
        }

        // 通过 Bukkit 事件系统传递放置事件
        var event = new BlockPlaceEvent(
                target,
                target.getState(),
                target.getRelative(BlockFace.DOWN),
                item,
                player,
                true,
                player.getActiveItemHand()
        );

        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled() || !event.canBuild()) {
            return false;
        }

        Bukkit.getPluginManager().callEvent(event);

        if (event.isCancelled()) {
            return false;
        }

        // 执行放置
        target.setBlockData(newData, true);

        // 播放方块自身的放置音效
        target.getWorld().playSound(
                target.getLocation().add(0.5, 0.5, 0.5),
                newData.getSoundGroup().getPlaceSound(),
                SoundCategory.BLOCKS,
                (newData.getSoundGroup().getVolume() + 1.0f) / 2.0f,
                newData.getSoundGroup().getPitch() * 0.8f
                        + newData.getSoundGroup().getPitch() * 0.2f
        );

        return true;
    }

    private static BlockFace getPlacementFacing(Player player) {
        return player.getFacing().getOppositeFace();
    }
}
