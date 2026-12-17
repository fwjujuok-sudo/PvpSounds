package dev.pvpsounds.gui;

import java.util.function.Consumer;
import java.util.function.Function;

import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

final class RangeSlider extends SliderWidget {
	private final String label;
	private final float min;
	private final float max;
	private final float step;
	private final Function<Float, String> formatter;
	private final Consumer<Float> setter;

	RangeSlider(int x, int y, int width, int height, String label, float min, float max, float step,
			float current, Function<Float, String> formatter, Consumer<Float> setter) {
		super(x, y, width, height, Text.empty(), (current - min) / (max - min));
		this.label = label;
		this.min = min;
		this.max = max;
		this.step = step;
		this.formatter = formatter;
		this.setter = setter;
		updateMessage();
	}

	private float currentValue() {
		float v = min + (float) this.value * (max - min);
		v = Math.round(v / step) * step;
		return Math.max(min, Math.min(max, v));
	}

	@Override
	protected void updateMessage() {
		if (label == null) {
			return;
		}
		setMessage(Text.literal(label + ": " + formatter.apply(currentValue())));
	}

	@Override
	protected void applyValue() {
		setter.accept(currentValue());
	}
}
