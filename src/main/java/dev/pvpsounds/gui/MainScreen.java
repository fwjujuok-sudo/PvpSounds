package dev.pvpsounds.gui;

import dev.pvpsounds.config.PvpSoundsConfig;
import dev.pvpsounds.config.SoundRule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class MainScreen extends Screen {
	private final Screen parent;

	public MainScreen(Screen parent) {
		super(Text.literal("PvP Sounds"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		PvpSoundsConfig cfg = PvpSoundsConfig.get();
		int w = 260;
		int x = this.width / 2 - w / 2;
		int y = Math.max(34, this.height / 2 - 100);
		int step = 24;

		addRule(x, y, w, "Hit Player", cfg.hit);
		y += step;
		addRule(x, y, w, "Critical Hit", cfg.crit);
		y += step;
		addRule(x, y, w, "Shield Disable", cfg.shieldBreak);
		y += step;
		addRule(x, y, w, "Throw XP Bottle", cfg.expBottle);
		y += step;
		addRule(x, y, w, "Any Splash Potion", cfg.splashAny);
		y += step;

		addDrawableChild(ButtonWidget.builder(Text.literal("Specific Splash Potions..."),
				b -> this.client.setScreen(new PotionListScreen(this)))
				.dimensions(x, y, w, 20).build());
		y += step;

		addDrawableChild(ButtonWidget.builder(critToggleLabel(cfg),
				b -> {
					cfg.critReplacesHit = !cfg.critReplacesHit;
					b.setMessage(critToggleLabel(cfg));
				})
				.dimensions(x, y, w, 20).build());
		y += step;

		addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
				.dimensions(x, y, w, 20).build());
	}

	private void addRule(int x, int y, int w, String name, SoundRule rule) {
		addDrawableChild(ButtonWidget.builder(UiText.ruleLabel(name, rule),
				b -> this.client.setScreen(new EventSettingsScreen(this, name, rule)))
				.dimensions(x, y, w, 20).build());
	}

	private static Text critToggleLabel(PvpSoundsConfig cfg) {
		return Text.literal("Crit sound replaces hit sound: ").append(UiText.onOff(cfg.critReplacesHit));
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 14, 0xFFFFFFFF);
	}

	@Override
	public void close() {
		PvpSoundsConfig.save();
		this.client.setScreen(parent);
	}
}
