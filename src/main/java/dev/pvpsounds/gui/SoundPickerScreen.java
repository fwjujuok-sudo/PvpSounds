package dev.pvpsounds.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import dev.pvpsounds.SoundPlayer;
import dev.pvpsounds.config.SoundRule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

/** Searchable, paged list of every Minecraft sound event. */
public class SoundPickerScreen extends Screen {
	private static List<String> allSounds;

	private final Screen parent;
	private final SoundRule rule;

	private List<String> filtered = List.of();
	private String query = "";
	private int page = 0;
	private int rows = 8;

	private TextFieldWidget search;
	private final List<ButtonWidget> rowButtons = new ArrayList<>();
	private ButtonWidget prevButton;
	private ButtonWidget nextButton;
	private int navY;

	public SoundPickerScreen(Screen parent, SoundRule rule) {
		super(Text.literal("Select Minecraft Sound"));
		this.parent = parent;
		this.rule = rule;
	}

	private static List<String> allSounds() {
		if (allSounds == null) {
			allSounds = Registries.SOUND_EVENT.getIds().stream()
					.map(Identifier::toString)
					.sorted()
					.collect(Collectors.toList());
		}
		return allSounds;
	}

	@Override
	protected void init() {
		int w = 260;
		int x = this.width / 2 - w / 2;

		search = new TextFieldWidget(this.textRenderer, x, 34, w, 18, Text.literal("Search"));
		search.setPlaceholder(Text.literal("Search... (anvil, bell, hit, levelup)"));
		search.setMaxLength(64);
		search.setText(query);
		search.setChangedListener(s -> {
			query = s;
			page = 0;
			refilter();
		});
		addDrawableChild(search);
		setInitialFocus(search);

		rows = Math.max(3, Math.min(10, (this.height - 120) / 22));
		rowButtons.clear();
		int top = 58;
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
		addDrawableChild(ButtonWidget.builder(Text.literal("Back"), b -> close())
				.dimensions(x + 86, navY, w - 172, 20).build());

		refilter();
	}

	private void refilter() {
		String q = query.toLowerCase(Locale.ROOT).trim();
		filtered = allSounds().stream()
				.filter(s -> q.isEmpty() || s.contains(q))
				.collect(Collectors.toList());
		refreshRows();
	}

	private void refreshRows() {
		int maxPage = Math.max(0, (filtered.size() - 1) / rows);
		page = Math.max(0, Math.min(page, maxPage));
		boolean fileActive = rule.file != null && !rule.file.isBlank();

		for (int i = 0; i < rowButtons.size(); i++) {
			ButtonWidget b = rowButtons.get(i);
			int idx = page * rows + i;
			if (idx < filtered.size()) {
				String id = filtered.get(idx);
				boolean selected = !fileActive && id.equals(rule.sound);
				Text label = Text.literal((selected ? "> " : "") + UiText.shortSound(id))
						.formatted(selected ? Formatting.GREEN : Formatting.WHITE);
				b.setMessage(label);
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
		if (idx >= filtered.size()) {
			return;
		}
		rule.sound = filtered.get(idx);
		rule.file = ""; // switching to a Minecraft sound clears any custom file
		SoundPlayer.playNow(rule);
		refreshRows();
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 12, 0xFFFFFFFF);
		context.drawCenteredTextWithShadow(this.textRenderer,
				Text.literal("Click a sound to select it and hear a preview").formatted(Formatting.GRAY),
				this.width / 2, 22, 0xFFAAAAAA);

		int maxPage = Math.max(0, (filtered.size() - 1) / rows) + 1;
		context.drawCenteredTextWithShadow(this.textRenderer,
				Text.literal("Page " + (page + 1) + "/" + maxPage + "  -  " + filtered.size() + " sounds"),
				this.width / 2, navY + 26, 0xFFAAAAAA);
	}

	@Override
	public void close() {
		this.client.setScreen(parent);
	}
}
