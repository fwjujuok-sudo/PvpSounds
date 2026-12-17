package dev.pvpsounds.config;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import dev.pvpsounds.PvpSoundsClient;
import net.fabricmc.loader.api.FabricLoader;

/** Saved to .minecraft/config/pvpsounds.json */
public class PvpSoundsConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static PvpSoundsConfig instance = new PvpSoundsConfig();

	public SoundRule hit = new SoundRule("minecraft:entity.arrow.hit_player");
	public SoundRule crit = new SoundRule("minecraft:entity.firework_rocket.blast");
	public SoundRule shieldBreak = new SoundRule("minecraft:item.shield.break");
	public SoundRule expBottle = new SoundRule("minecraft:entity.experience_orb.pickup");
	public SoundRule splashAny = new SoundRule("minecraft:block.amethyst_block.chime");

	/** Per-potion rules, keyed by potion id path, e.g. "strong_healing". */
	public Map<String, SoundRule> potions = new LinkedHashMap<>();

	/** If a crit sound is enabled and the hit was a crit, skip the normal hit sound. */
	public boolean critReplacesHit = true;

	/** How many ticks to wait for the server to confirm a hit / shield disable (20 ticks = 1s). */
	public int confirmWindowTicks = 12;

	public static PvpSoundsConfig get() {
		return instance;
	}

	public SoundRule potionRule(String potionId) {
		return potions.computeIfAbsent(potionId, k -> new SoundRule(splashAny.sound));
	}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("pvpsounds.json");
	}

	public static void load() {
		Path p = path();
		if (Files.exists(p)) {
			try (Reader reader = Files.newBufferedReader(p)) {
				PvpSoundsConfig loaded = GSON.fromJson(reader, PvpSoundsConfig.class);
				if (loaded != null) {
					instance = loaded;
				}
			} catch (Exception e) {
				PvpSoundsClient.LOGGER.error("Could not read pvpsounds.json, using defaults", e);
			}
		}
		instance.sanitize();
		save();
	}

	public static void save() {
		try (Writer writer = Files.newBufferedWriter(path())) {
			GSON.toJson(instance, writer);
		} catch (Exception e) {
			PvpSoundsClient.LOGGER.error("Could not save pvpsounds.json", e);
		}
	}

	/** Repairs anything missing or out of range (e.g. after hand-editing the JSON). */
	private void sanitize() {
		PvpSoundsConfig defaults = new PvpSoundsConfig();
		if (hit == null) hit = defaults.hit;
		if (crit == null) crit = defaults.crit;
		if (shieldBreak == null) shieldBreak = defaults.shieldBreak;
		if (expBottle == null) expBottle = defaults.expBottle;
		if (splashAny == null) splashAny = defaults.splashAny;
		if (potions == null) potions = new LinkedHashMap<>();
		potions.values().removeIf(r -> r == null);

		fix(hit);
		fix(crit);
		fix(shieldBreak);
		fix(expBottle);
		fix(splashAny);
		potions.values().forEach(PvpSoundsConfig::fix);

		confirmWindowTicks = Math.max(4, Math.min(40, confirmWindowTicks));
	}

	private static void fix(SoundRule r) {
		if (r.sound == null || r.sound.isBlank()) {
			r.sound = "minecraft:entity.experience_orb.pickup";
		}
		if (r.file == null) {
			r.file = "";
		}
		r.volume = Math.max(0.0f, Math.min(1.0f, r.volume));
		r.pitch = Math.max(0.5f, Math.min(2.0f, r.pitch));
	}
}
