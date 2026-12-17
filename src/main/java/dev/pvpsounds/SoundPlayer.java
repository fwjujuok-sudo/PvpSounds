package dev.pvpsounds;

import dev.pvpsounds.config.SoundRule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;

public final class SoundPlayer {
	private SoundPlayer() {
	}

	/** Plays the rule's sound only if it is enabled. */
	public static void play(SoundRule rule) {
		if (rule != null && rule.enabled) {
			playNow(rule);
		}
	}

	/** Plays the rule's sound regardless of the enabled flag (used for previews). */
	public static void playNow(SoundRule rule) {
		// A custom file from the pvpsounds folder takes priority over a Minecraft sound.
		if (rule.file != null && !rule.file.isBlank()) {
			CustomSounds.play(rule.file, rule.volume, rule.pitch);
			return;
		}
		Identifier id = Identifier.tryParse(rule.sound);
		if (id == null) {
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) {
			return;
		}
		// Played at the player's own position so it is always full volume and centered.
		mc.getSoundManager().play(new PositionedSoundInstance(SoundEvent.of(id), SoundCategory.MASTER,
				rule.volume, rule.pitch, Random.create(), mc.player.getX(), mc.player.getY(), mc.player.getZ()));
	}
}
