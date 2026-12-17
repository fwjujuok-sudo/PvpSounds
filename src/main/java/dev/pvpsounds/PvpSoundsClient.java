package dev.pvpsounds;

import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import dev.pvpsounds.config.PvpSoundsConfig;
import dev.pvpsounds.gui.MainScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;

public class PvpSoundsClient implements ClientModInitializer {
	public static final String MOD_ID = "pvpsounds";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static KeyBinding openMenuKey;

	@Override
	public void onInitializeClient() {
		CustomSounds.ensureDir();
		PvpSoundsConfig.load();

		// Warm the cache for custom files that are already configured.
		PvpSoundsConfig cfg = PvpSoundsConfig.get();
		CustomSounds.preload(cfg.hit.file);
		CustomSounds.preload(cfg.crit.file);
		CustomSounds.preload(cfg.shieldBreak.file);
		CustomSounds.preload(cfg.expBottle.file);
		CustomSounds.preload(cfg.splashAny.file);
		cfg.potions.values().forEach(r -> CustomSounds.preload(r.file));

		KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));
		openMenuKey = KeyBindingHelper.registerKeyBinding(
				new KeyBinding("key.pvpsounds.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openMenuKey.wasPressed()) {
				if (client.currentScreen == null) {
					client.setScreen(new MainScreen(null));
				}
			}
		});

		CombatSounds.init();
	}
}
