package dev.pvpsounds.config;

/** One configurable sound: on/off, which sound, and how it plays. */
public class SoundRule {
	public boolean enabled = false;

	/** Minecraft sound event id, used when {@link #file} is empty. */
	public String sound = "minecraft:entity.experience_orb.pickup";

	/** File name inside the pvpsounds folder (mp3/wav/ogg). Empty = use {@link #sound}. */
	public String file = "";

	public float volume = 1.0f;
	public float pitch = 1.0f;

	public SoundRule() {
	}

	public SoundRule(String sound) {
		this.sound = sound;
	}
}
