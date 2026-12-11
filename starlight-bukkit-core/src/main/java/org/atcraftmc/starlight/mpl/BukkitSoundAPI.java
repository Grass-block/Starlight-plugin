package org.atcraftmc.starlight.mpl;

import org.starfishlab.starlight.mpl.api.ActorHandle;
import org.starfishlab.starlight.mpl.api.PlayerSoundAPI;

public final class BukkitSoundAPI implements PlayerSoundAPI {

    @Override
    public void play(ActorHandle player, Sound sound) {
        play(player, sound, SoundCategory.MASTER, 1.0f, 1.0f);
    }

    @Override
    public void play(ActorHandle player, Sound sound, SoundCategory category, float volume, float pitch) {
        var bukkitPlayer = ((BukkitActorHandle) player).getHandleAsPlayer();
        var bukkitSound = switch (sound) {
            case WARP -> org.bukkit.Sound.ENTITY_ENDERMAN_TELEPORT;
            default -> org.bukkit.Sound.valueOf(sound.name());
        };
        var bukkitCategory = org.bukkit.SoundCategory.valueOf(category.name());
        var bukkitPitch = sound == Sound.WARP ? 0.0f : pitch;
        bukkitPlayer.playSound(bukkitPlayer.getLocation(), bukkitSound, bukkitCategory, volume, bukkitPitch);
    }
}
