package dev.pvpsounds.gui;

import dev.pvpsounds.config.SoundRule;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

final class UiText {
	private UiText() {
	}

	static String shortSound(String id) {
		return id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
	}

	/** What the rule currently plays: the custom file if set, else the Minecraft sound. */
	static String describe(SoundRule r) {
		return r.file != null && !r.file.isBlank() ? r.file : shortSound(r.sound);
	}

	static Text onOff(boolean on) {
		return Text.literal(on ? "ON" : "OFF").formatted(on ? Formatting.GREEN : Formatting.RED);
	}

	static Text ruleLabel(String name, SoundRule r) {
		MutableText t = Text.literal(name + ": ");
		t.append(onOff(r.enabled));
		t.append(Text.literal("  " + describe(r)).formatted(Formatting.GRAY));
		return t;
	}
}
