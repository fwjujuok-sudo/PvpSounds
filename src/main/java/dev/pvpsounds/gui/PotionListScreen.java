package dev.pvpsounds.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import dev.pvpsounds.config.PvpSoundsConfig;
import dev.pvpsounds.config.SoundRule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.registry.Registries;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

/** Pick which potion to give its own sound. Plays when you throw that splash potion. */
public class PotionListScreen extends Screen {
	private static final Set<String> NO_EFFECT = Set.of("water", "mundane", "thick", "awkward");
	private static List<String> potionIds;

	private final Screen parent;
	private int page = 0;
	private int rows = 8;
	private final List<ButtonWidget> rowButtons = new ArrayList<>();
	private ButtonWidget prevButton;
	private ButtonWidget nextButton;
	private int navY;

	public PotionListScreen(Screen parent) {
		super(Text.literal("Specific Splash Potions"));
		this.parent = parent;
	}

	private static List<String> potionIds() {
		if (potionIds == null) {
			potionIds = Registries.POTION.getIds().stream()
					.filter(id -> id.getNamespace().equals("minecraft"))
					.map(Identifier::getPath)
					.filter(p -> !NO_EFFECT.contains(p))
					.sorted()
					.collect(Collectors.toList());
		}
		return potionIds;
	}

	@Override
	protected void init() {
		int w = 260;
		int x = this.width / 2 - w / 2;

		rows = Math.max(3, Math.min(10, (this.height - 100) / 22));
		rowButtons.clear();
		int top = 40;
		for (int i = 0; i < rows; i++) {
			final int index = i;
			ButtonWidget b = ButtonWidget.builder(Text.empty(), btn -> open(index))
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

		refreshRows();
	}

	private void refreshRows() {
		List<String> ids = potionIds();
		PvpSoundsConfig cfg = PvpSoundsConfig.get();
		int maxPage = Math.max(0, (ids.size() - 1) / rows);
		page = Math.max(0, Math.min(page, maxPage));

		for (int i = 0; i < rowButtons.size(); i++) {
			ButtonWidget b = rowButtons.get(i);
			int idx = page * rows + i;
			if (idx < ids.size()) {
				String id = ids.get(idx);
				SoundRule r = cfg.potions.get(id);
				MutableText label = Text.literal(id.replace('_', ' ') + ": ");
				if (r == null) {
					label.append(Text.literal("OFF").formatted(Formatting.RED));
				} else {
					label.append(UiText.onOff(r.enabled));
					label.append(Text.literal("  " + UiText.describe(r)).formatted(Formatting.GRAY));
				}
				b.setMessage(label);
				b.visible = true;
			} else {
				b.visible = false;
			}
		}
		prevButton.active = page > 0;
		nextButton.active = page < maxPage;
	}

	private void open(int rowIndex) {
		List<String> ids = potionIds();
		int idx = page * rows + rowIndex;
		if (idx >= ids.size()) {
			return;
		}
		String id = ids.get(idx);
		this.client.setScreen(new EventSettingsScreen(this, "Splash: " + id.replace('_', ' '),
				PvpSoundsConfig.get().potionRule(id)));
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 12, 0xFFFFFFFF);
		context.drawCenteredTextWithShadow(this.textRenderer,
				Text.literal("A potion with its own sound overrides 'Any Splash Potion'").formatted(Formatting.GRAY),
				this.width / 2, 24, 0xFFAAAAAA);
		int maxPage = Math.max(0, (potionIds().size() - 1) / rows) + 1;
		context.drawCenteredTextWithShadow(this.textRenderer,
				Text.literal("Page " + (page + 1) + "/" + maxPage),
				this.width / 2, navY + 26, 0xFFAAAAAA);
	}

	@Override
	public void close() {
		PvpSoundsConfig.save();
		this.client.setScreen(parent);
	}
}
