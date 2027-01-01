package dev.fable.client.module.settings;

import dev.fable.client.FableClient;

public final class CycleSetting extends Setting {
	private String[] options;
	private int index;

	public CycleSetting(String name, String description, String[] options, int defaultIndex) {
		super(name, description);
		this.options = options;
		this.index = Math.max(0, Math.min(options.length - 1, defaultIndex));
	}

	public String getSelected() {
		return this.options[this.index];
	}

	public int getIndex() {
		return this.index;
	}

	public boolean isSelected(String option) {
		return this.options[this.index].equals(option);
	}

	public void cycleForward() {
		this.index = (this.index + 1) % this.options.length;
	}

	public void cycleBackward() {
		this.index = (this.index - 1 + this.options.length) % this.options.length;
	}

	public void setOptions(String[] newOptions, int defaultIndex) {
		this.options = newOptions;
		this.index = Math.max(0, Math.min(newOptions.length - 1, defaultIndex));
	}

	@Override
	public String save() {
		return String.valueOf(this.index);
	}

	@Override
	public void load(String value) {
		try {
			int parsed = Integer.parseInt(value);
			if (parsed >= 0 && parsed < this.options.length) {
				this.index = parsed;
			}
		} catch (NumberFormatException numberFormatException) {
			FableClient.LOGGER.debug("[CycleSetting] suppressed NumberFormatException", numberFormatException);
		}
	}
}
