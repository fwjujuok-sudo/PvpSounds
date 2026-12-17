package dev.pvpsounds.gui;

import java.util.ArrayList;
import java.util.List;

import dev.pvpsounds.CustomSounds;
import dev.pvpsounds.SoundPlayer;
import dev.pvpsounds.config.SoundRule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Lists the .mp3 / .wav / .ogg files found in the pvpsounds folder. */
public class CustomFilePickerScreen extends Screen {
	private final Screen parent;
	private final SoundRule rule;

	private List<String> files = List.of();
	private int page = 0;
	private int rows = 6;
	private final List<ButtonWidget> rowButtons = new ArrayList<>();
	private ButtonWidget prevButton;
	private ButtonWidget nextButton;
	private int navY;

	public CustomFilePickerScreen(Screen parent, SoundRule rule) {
		super(Text.literal("Select Custom Sound File"));
		this.parent = parent;
		this.rule = rule;
	}

	@Override
	protected void init() {
		int w = 260;
		int x = this.width / 2 - w / 2;

		rows = Math.max(3, Math.min(10, (this.height - 150) / 22));
		rowButtons.clear();
		int top = 62;
		for (int i = 0; i < rows; i++) {
			final int index = i;
			ButtonWidget b = ButtonWidget.builder(Text.empty(), btn -> pick(index))
					.dimensions(x, top + i * 22, w, 20).build();
			rowButtons.add(b);
			addDrawableChild(b);
		}

		navY = top + rows * 22 + 4;
		prevButton = ButtonWidget.builder(Text.literal("< Prev"), b -> {
			page--;
			refreshRows();
		}).dimensions(x, navY, 80, 20).build();
		nextButton = ButtonWidget.builder(Text.literal("Next >"), b -> {
			page++;
			refreshRows();
		}).dimensions(x + w - 80, navY, 80, 20).build();
		addDrawableChild(prevButton);
		addDrawableChild(nextButton);
		addDrawableChild(ButtonWidget.builder(Text.literal("Refresh"), b -> reload())
				.dimensions(x + 86, navY, w - 172, 20).build());

		int y2 = navY + 24;
		addDrawableChild(ButtonWidget.builder(Text.literal("Open Sounds Folder"), b -> CustomSounds.openFolder())
				.dimensions(x, y2, 128, 20).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("Back"), b -> close())
				.dimensions(x + w - 128, y2, 128, 20).build());

		reload();
	}

	private void reload() {
		files = CustomSounds.list();
		refreshRows();
	}

	private void refreshRows() {
		int maxPage = Math.max(0, (files.size() - 1) / rows);
		page = Math.max(0, Math.min(page, maxPage));

		for (int i = 0; i < rowButtons.size(); i++) {
			ButtonWidget b = rowButtons.get(i);
			int idx = page * rows + i;
			if (idx < files.size()) {
				String name = files.get(idx);
				boolean selected = name.equals(rule.file);
				b.setMessage(Text.literal((selected ? "> " : "") + name)
						.formatted(selected ? Formatting.GREEN : Formatting.WHITE));
				b.visible = true;
			} else {
				b.visible = false;
			}
		}
		prevButton.active = page > 0;
		nextButton.active = page < maxPage;
	}

	private void pick(int rowIndex) {
		int idx = page * rows + rowIndex;
		if (idx >= files.size()) {
			return;
		}
		rule.file = files.get(idx);
		CustomSounds.preload(rule.file);
		SoundPlayer.playNow(rule);
		refreshRows();
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 12, 0xFFFFFFFF);
		context.drawCenteredTextWithShadow(this.textRenderer,
				Text.literal("Put .mp3 / .wav / .ogg files in the 'pvpsounds' folder in your Minecraft folder")
						.formatted(Formatting.GRAY),
				this.width / 2, 26, 0xFFAAAAAA);
		context.drawCenteredTextWithShadow(this.textRenderer,
				Text.literal("then press Refresh. Click a file to select it.").formatted(Formatting.GRAY),
				this.width / 2, 38, 0xFFAAAAAA);

		if (files.isEmpty()) {
			context.drawCenteredTextWithShadow(this.textRenderer,
					Text.literal("No sound files found yet.").formatted(Formatting.YELLOW),
					this.width / 2, 66, 0xFFFFFF55);
		} else {
			int maxPage = Math.max(0, (files.size() - 1) / rows) + 1;
			context.drawCenteredTextWithShadow(this.textRenderer,
					Text.literal("Page " + (page + 1) + "/" + maxPage + "  -  " + files.size() + " files"),
					this.width / 2, navY + 50, 0xFFAAAAAA);
		}
	}

	@Override
	public void close() {
		this.client.setScreen(parent);
	}
}
