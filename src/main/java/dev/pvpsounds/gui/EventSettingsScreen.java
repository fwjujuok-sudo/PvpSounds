package dev.pvpsounds.gui;

import dev.pvpsounds.CustomSounds;
import dev.pvpsounds.SoundPlayer;
import dev.pvpsounds.config.PvpSoundsConfig;
import dev.pvpsounds.config.SoundRule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Settings for a single sound rule: on/off, sound source, volume, pitch, test. */
public class EventSettingsScreen extends Screen {
	private final Screen parent;
	private final SoundRule rule;

	public EventSettingsScreen(Screen parent, String name, SoundRule rule) {
		super(Text.literal(name));
		this.parent = parent;
		this.rule = rule;
	}

	private boolean usingFile() {
		return rule.file != null && !rule.file.isBlank();
	}

	@Override
	protected void init() {
		int w = 260;
		int x = this.width / 2 - w / 2;
		int y = Math.max(34, this.height / 2 - 96);
		int step = 24;

		addDrawableChild(ButtonWidget.builder(toggleLabel(), b -> {
			rule.enabled = !rule.enabled;
			b.setMessage(toggleLabel());
		}).dimensions(x, y, w, 20).build());
		y += step;

		Text mcLabel = Text.literal("Minecraft Sound: ")
				.append(Text.literal(UiText.shortSound(rule.sound))
						.formatted(usingFile() ? Formatting.GRAY : Formatting.GREEN));
		addDrawableChild(ButtonWidget.builder(mcLabel,
				b -> this.client.setScreen(new SoundPickerScreen(this, rule)))
				.dimensions(x, y, w, 20).build());
		y += step;

		Text fileLabel = Text.literal("Custom File (mp3/wav/ogg): ")
				.append(Text.literal(usingFile() ? rule.file : "none")
						.formatted(usingFile() ? Formatting.GREEN : Formatting.GRAY));
		addDrawableChild(ButtonWidget.builder(fileLabel,
				b -> this.client.setScreen(new CustomFilePickerScreen(this, rule)))
				.dimensions(x, y, w, 20).build());
		y += step;

		addDrawableChild(new RangeSlider(x, y, w, 20, "Volume", 0.0f, 1.0f, 0.05f, rule.volume,
				v -> Math.round(v * 100) + "%", v -> rule.volume = v));
		y += step;

		addDrawableChild(new RangeSlider(x, y, w, 20, "Pitch", 0.5f, 2.0f, 0.05f, rule.pitch,
				v -> String.format("%.2f", v), v -> rule.pitch = v));
		y += step;

		addDrawableChild(ButtonWidget.builder(Text.literal("Test Sound"), b -> SoundPlayer.playNow(rule))
				.dimensions(x, y, w, 20).build());
		y += step;

		addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
				.dimensions(x, y, w, 20).build());
	}

	private Text toggleLabel() {
		return Text.literal("Enabled: ").append(UiText.onOff(rule.enabled));
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 14, 0xFFFFFFFF);
		Text hint = Text.literal(usingFile()
				? "Playing your custom file. Pick a Minecraft sound to switch back."
				: "Playing a Minecraft sound. Pick a custom file to use your own.")
				.formatted(Formatting.GRAY);
		context.drawCenteredTextWithShadow(this.textRenderer, hint, this.width / 2, 24, 0xFFAAAAAA);
	}

	@Override
	public void close() {
		PvpSoundsConfig.save();
		CustomSounds.preload(rule.file);
		this.client.setScreen(parent);
	}
}
