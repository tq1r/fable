package dev.fable.client.module.settings;

import dev.fable.client.FableClient;

public final class SliderSetting extends Setting {
	private double value;
	private final double min;
	private final double max;
	private final double step;
	private final String suffix;

	public SliderSetting(String name, String description, double value, double min, double max, double step, String suffix) {
		super(name, description);
		this.min = min;
		this.max = max;
		this.step = step;
		this.suffix = suffix;
		this.setValue(value);
	}

	public double getValue() {
		return this.value;
	}

	public int getValueInt() {
		return (int) Math.round(this.value);
	}

	public void setValue(double value) {
		double snapped = (double) Math.round((value - this.min) / this.step) * this.step + this.min;
		this.value = Math.max(this.min, Math.min(this.max, snapped));
	}

	public void setByFraction(double fraction) {
		this.setValue(this.min + (this.max - this.min) * Math.max(0.0, Math.min(1.0, fraction)));
	}

	public double getStep() {
		return this.step;
	}

	public double getFraction() {
		return (this.value - this.min) / (this.max - this.min);
	}

	public String getDisplayValue() {
		return this.step >= 1.0 ? String.format("%.0f%s", this.value, this.suffix) : String.format("%.1f%s", this.value, this.suffix);
	}

	@Override
	public int getHeight() {
		return 24;
	}

	@Override
	public String save() {
		return String.valueOf(this.value);
	}

	@Override
	public void load(String value) {
		try {
			double parsed = Double.parseDouble(value);
			if (parsed >= this.min && parsed <= this.max) {
				this.setValue(parsed);
			}
		} catch (NumberFormatException numberFormatException) {
			FableClient.LOGGER.debug("[SliderSetting] suppressed NumberFormatException", numberFormatException);
		}
	}
}
