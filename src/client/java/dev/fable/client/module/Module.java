package dev.fable.client.module;

import dev.fable.client.FableClient;
import dev.fable.client.module.settings.Setting;
import dev.fable.client.toast.Toast;
import dev.fable.client.util.Animation;
import dev.fable.client.util.KeyNames;
import dev.fable.client.util.SoundManager;
import java.util.ArrayList;
import java.util.List;

/**
 * A toggleable client module. Ported from the old Aspirin client; gameplay
 * effects are not wired yet, so most modules are state-only for now.
 */
public class Module {
	private final String name;
	private final String description;
	private final Category category;
	private final List<Setting> settings = new ArrayList<Setting>();
	private boolean enabled;
	private int keybind = -1;
	private final Animation hudAnimation = new Animation(3.0);
	private boolean favorite = false;

	public Module(String name, String description, Category category) {
		this.name = name;
		this.description = description;
		this.category = category;
	}

	public String getName() {
		return this.name;
	}

	public String getDescription() {
		return this.description;
	}

	public Category getCategory() {
		return this.category;
	}

	public List<Setting> getSettings() {
		return this.settings;
	}

	public boolean isSettingWindowEmpty() {
		return this.settings.isEmpty();
	}

	public void addSetting(Setting setting) {
		this.settings.add(setting);
	}

	public boolean isEnabled() {
		return this.enabled;
	}

	public void setEnabled(boolean on) {
		if (on && !this.canEnable()) {
			if (FableClient.TOASTS != null && FableClient.LICENSE != null) {
				String msg;
				switch (FableClient.LICENSE.getState()) {
					case NO_LICENSE_BAKE:
						msg = "No license baked into this jar — buy and use the licensed build";
						break;
					case HWID_MISMATCH:
						msg = "License bound to another machine";
						break;
					case ACTIVATION_REQUIRED:
						msg = "License not activated — title screen → License button";
						break;
					case TAMPERED:
						msg = "Tamper detected — this copy is disabled";
						break;
					default:
						msg = "License required to enable modules";
						break;
				}
				FableClient.TOASTS.add(new Toast("License required", msg, Toast.Tone.LICENSE));
			}
			return;
		}
		if (this.enabled != on) {
			this.enabled = on;
			try {
				if (on) {
					this.onEnable();
				} else {
					this.onDisable();
				}
			} catch (RuntimeException var3) {
				FableClient.LOGGER.error("Module " + this.name + " failed to " + (on ? "enable" : "disable"), (Throwable) var3);
			}
			this.notifyHud();
			if (FableClient.CONFIG != null) {
				FableClient.CONFIG.scheduleSave();
			}
			// User-initiated toggle — play sound + fire toast notification
			if (on) {
				SoundManager.get().toggleOn();
				if (FableClient.TOASTS != null) {
					FableClient.TOASTS.add(Toast.activated(this.name));
				}
			} else {
				SoundManager.get().toggleOff();
				if (FableClient.TOASTS != null) {
					FableClient.TOASTS.add(Toast.deactivated(this.name));
				}
			}
		}
	}

	public void setEnabledSilently(boolean on) {
		if (this.enabled != on) {
			this.enabled = on;
			try {
				if (on) {
					this.onEnable();
				} else {
					this.onDisable();
				}
			} catch (RuntimeException var3) {
				FableClient.LOGGER.error("Module " + this.name + " failed to " + (on ? "enable" : "disable"), (Throwable) var3);
			}
			this.notifyHud();
			this.getHudAnimation().jump(this.enabled ? 1.0 : 0.0);
		}
	}

	public void toggle() {
		this.setEnabled(!this.enabled);
	}

	public void onKeyDown() {
		this.toggle();
	}

	public void onKeyUp() {
	}

	protected void onEnable() {
	}

	protected void onDisable() {
	}

	public int getKeybind() {
		return this.keybind;
	}

	public void setKeybind(int keybind) {
		this.keybind = keybind;
		if (FableClient.CONFIG != null) {
			FableClient.CONFIG.scheduleSave();
		}
	}

	protected void setDefaultKeybind(int keybind) {
		this.keybind = keybind;
	}

	public String getKeyName() {
		return KeyNames.getKeyName(this.keybind);
	}

	protected void notifyHud() {
		this.hudAnimation.setTarget(this.enabled ? 1.0 : 0.0);
	}

	public Animation getHudAnimation() {
		return this.hudAnimation;
	}

	public boolean isFavorite() {
		return this.favorite;
	}

	public void setFavorite(boolean fav) {
		this.favorite = fav;
		if (FableClient.CONFIG != null) {
			FableClient.CONFIG.scheduleSave();
		}
	}

	public static int getFps() {
		return FableClient.FPS.get();
	}

	private boolean canEnable() {
		if (FableClient.LICENSE == null) {
			return true;
		}
		return FableClient.LICENSE.isLicensed();
	}
}
