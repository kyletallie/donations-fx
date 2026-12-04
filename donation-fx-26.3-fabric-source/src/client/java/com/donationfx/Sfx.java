package com.donationfx;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Plays built-in Minecraft sounds by their id (so no sound files are needed). */
final class Sfx {
	private static final Map<String, SoundEvent> CACHE = new HashMap<>();
	private static boolean warned;

	private Sfx() {
	}

	/**
	 * @param path   vanilla sound id without "minecraft:", e.g. "entity.player.levelup"
	 * @param pitch  1.0 = normal, higher = squeakier
	 * @param layers how many copies to play at once (louder / fuller sound)
	 */
	static void play(String path, float pitch, int layers) {
		if (!FxConfig.sound) {
			return;
		}
		try {
			SoundEvent event = CACHE.computeIfAbsent(path,
				p -> SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(p)));
			for (int i = 0; i < layers; i++) {
				Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(event), pitch));
			}
		} catch (RuntimeException e) {
			if (!warned) {
				warned = true;
				DonationFxClient.LOGGER.warn("Could not play sound {}: {}", path, e.toString());
			}
		}
	}
}
