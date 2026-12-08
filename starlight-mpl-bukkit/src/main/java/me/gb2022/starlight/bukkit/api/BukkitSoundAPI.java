package me.gb2022.starlight.bukkit.api;

import me.gb2022.starlight.mpl.api.PlayerHandle;
import me.gb2022.starlight.mpl.api.PlayerSoundAPI;

public final class BukkitSoundAPI implements PlayerSoundAPI {

    @Override
    public void play(PlayerHandle player, Sound sound) {
        play(player, sound, SoundCategory.MASTER, 1.0f, 1.0f);
    }

    @Override
    public void play(PlayerHandle player, Sound sound, SoundCategory category, float volume, float pitch) {
        var bukkitPlayer = ((BukkitPlayerHandle) player).getHandle();
        var bukkitSound = switch (sound) {
            case WARP -> org.bukkit.Sound.ENTITY_ENDERMAN_TELEPORT;
            default -> org.bukkit.Sound.valueOf(sound.name());
        };
        var bukkitCategory = org.bukkit.SoundCategory.valueOf(category.name());
        var bukkitPitch = sound == Sound.WARP ? 0.0f : pitch;
        bukkitPlayer.playSound(bukkitPlayer.getLocation(), bukkitSound, bukkitCategory, volume, bukkitPitch);
    }
}
