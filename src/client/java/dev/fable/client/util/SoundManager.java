package dev.fable.client.util;

/**
 * UI sound facade. The old Aspirin client shipped custom .ogg UI sounds;
 * Fable carries no audio assets yet, so every hook is a silent no-op with
 * the same API surface (settings from the Sounds module still persist).
 */
public final class SoundManager {
	private static final SoundManager INSTANCE = new SoundManager();

	private boolean enabled = true;
	private boolean toggleSoundsEnabled = true;
	private boolean clickSoundsEnabled = true;
	private boolean toastChimesEnabled = true;
	private float volume = 0.6f;

	private SoundManager() {
	}

	public static SoundManager get() {
		return INSTANCE;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public boolean isEnabled() {
		return this.enabled;
	}

	public void setVolume(float volume) {
		this.volume = Math.max(0.0f, Math.min(1.0f, volume));
	}

	public float getVolume() {
		return this.volume;
	}

	public void setToggleSoundsEnabled(boolean v) {
		this.toggleSoundsEnabled = v;
	}

	public boolean isToggleSoundsEnabled() {
		return this.toggleSoundsEnabled;
	}

	public void setClickSoundsEnabled(boolean v) {
		this.clickSoundsEnabled = v;
	}

	public boolean isClickSoundsEnabled() {
		return this.clickSoundsEnabled;
	}

	public void setToastChimesEnabled(boolean v) {
		this.toastChimesEnabled = v;
	}

	public boolean isToastChimesEnabled() {
		return this.toastChimesEnabled;
	}

	public void click() {
		// no-op (no audio assets)
	}

	public void toggleOn() {
		// no-op (no audio assets)
	}

	public void toggleOff() {
		// no-op (no audio assets)
	}

	public void playNotify(float pitch) {
		// no-op (no audio assets)
	}
}
