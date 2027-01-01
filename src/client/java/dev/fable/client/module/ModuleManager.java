package dev.fable.client.module;

import dev.fable.client.FableClient;
import dev.fable.client.gui.HudEditor;
import dev.fable.client.gui.HudEditorScreen;
import dev.fable.client.gui.ModuleCatalog;
import dev.fable.client.module.settings.CheckboxSetting;
import dev.fable.client.module.settings.ColorSetting;
import dev.fable.client.module.settings.CycleSetting;
import dev.fable.client.module.settings.KeybindSetting;
import dev.fable.client.module.settings.Setting;
import dev.fable.client.module.settings.SliderSetting;
import dev.fable.client.module.settings.TextSetting;
import dev.fable.client.modules.client.FontModule;
import dev.fable.client.modules.client.SoundModule;
import dev.fable.client.modules.client.ThemeCustomColorsModule;
import dev.fable.client.modules.client.ThemePresetModule;
import dev.fable.client.theme.Theme;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;

/**
 * Module registry + global keybind routing. Modules are built from the
 * ported {@link ModuleCatalog} (the old Aspirin client's module list,
 * settings and defaults), with the four hand-written client modules
 * (Custom Colors / Sounds / Font / theme presets) constructed directly,
 * mirroring the original registration order.
 */
public final class ModuleManager {
	private final List<Module> modules = new ArrayList<Module>();
	// Lookup indexes — module list is fixed after registerModules(), so these
	// are built once instead of scanning on every mixin/frame call site.
	private final java.util.Map<String, Module> byName = new java.util.HashMap<String, Module>();
	private final java.util.Map<Category, List<Module>> byCategory = new java.util.HashMap<Category, List<Module>>();

	public void registerModules() {
		for (ModuleCatalog.ModuleDef def : ModuleCatalog.CATALOG) {
			Module module;
			switch (def.name()) {
				case "Custom Colors":
					module = new ThemeCustomColorsModule();
					break;
				case "Sounds":
					module = new SoundModule();
					break;
				case "Font":
					module = new FontModule();
					break;
				default:
					module = this.buildFromDef(def);
					break;
			}
			this.register(module);
			// Theme presets sit between Custom Colors and Sounds, exactly as
			// in the original registration order.
			if ("Custom Colors".equals(def.name())) {
				for (Theme theme : Theme.presets()) {
					this.register(new ThemePresetModule(theme));
				}
			}
		}
		// Enable the Fable preset by default (radio-button: exactly one active).
		ThemePresetModule.activatePresetById("fable");
	}

	private Module buildFromDef(ModuleCatalog.ModuleDef def) {
		Category category = Category.valueOf(def.category().name());
		Module module = new Module(def.name(), def.desc(), category);
		for (ModuleCatalog.SettingDef s : def.settings()) {
			switch (s.kind()) {
				case CHECKBOX:
					module.addSetting(new CheckboxSetting(s.name(), s.desc(), s.boolDefault()));
					break;
				case SLIDER:
					module.addSetting(new SliderSetting(s.name(), s.desc(), s.sliderValue(), s.min(), s.max(), s.step(), s.suffix()));
					break;
				case CYCLE:
					module.addSetting(new CycleSetting(s.name(), s.desc(), s.options(), s.cycleDefault()));
					break;
				case COLOR:
					module.addSetting(new ColorSetting(s.name(), s.desc(), s.colorDefault()));
					break;
				case TEXT:
					module.addSetting(new TextSetting(s.name(), s.desc(), s.textDefault(), s.textMaxLength()));
					break;
				case KEYBIND:
					// Appended by register() as a real KeybindSetting.
					break;
			}
		}
		module.setDefaultKeybind(def.defaultKeybind());
		return module;
	}

	/**
	 * Global key routing (ported from the old Aspirin's key handler). Called
	 * by FableClient's per-tick GLFW polling with edge-triggered
	 * press (action 1) / release (action 0) events.
	 */
	public void onKeyPress(int key, int action) {
		// HUD Edit Mode: route arrow keys to HudEditor
		if (HudEditor.isEditMode() && action == 1) {
			// Arrow keys: 262=right, 263=left, 264=down, 265=up
			if (key == 262 || key == 263 || key == 264 || key == 265) {
				if (HudEditor.onKeyPressed(key, action)) {
					return;
				}
			}
		}
		// ESC exits edit mode
		if (HudEditor.isEditMode() && key == 256 && action == 1) {
			HudEditor.toggleEditMode();
			return;
		}
		if (!FableClient.isGuiOpen() || !FableClient.CLICK_GUI.isBinding()) {
			if (key == FableClient.getGuiKey()) {
				if (action == 1) {
					if (FableClient.isGuiOpen()) {
						FableClient.closeGui();
					} else {
						FableClient.openGui();
					}
				}
			} else if (key == FableClient.getHudEditKey() && action == 1) {
				if (HudEditor.isEditMode()) {
					if (FableClient.MC.screen instanceof HudEditorScreen) {
						FableClient.MC.setScreen(null);
					} else {
						HudEditor.toggleEditMode();
					}
				} else {
					// F8 with edit mode OFF: turn edit mode ON, then open the
					// HudEditorScreen so the player sees the controls overlay.
					HudEditor.toggleEditMode();
					FableClient.MC.setScreen((Screen) new HudEditorScreen());
				}
			} else if (!FableClient.isGuiOpen()) {
				// F8 (297) is a RESERVED GLOBAL KEY — never allow it to reach module keybinds.
				if (key == FableClient.getHudEditKey() || key == -1) {
					return;
				}
				// Edge-triggered keybind execution: only fire on key PRESS (action==1),
				// never on repeat (action==2) or release (action==0 for keyUp).
				if (action != 1) {
					// On key release (action==0), call onKeyUp for matching modules
					if (action == 0) {
						// Use a snapshot to avoid ConcurrentModificationException if
						// multiple modules which may add/remove listeners).
						java.util.List<Module> snapshot = new java.util.ArrayList<>(this.modules);
						for (Module module : snapshot) {
							if (module.getKeybind() != key) continue;
							try {
								module.onKeyUp();
							} catch (Exception e) {
								FableClient.LOGGER.error("[Fable] Keybind error: {} key={}", module.getName(), key, e);
							}
						}
					}
					return;
				}
				// Key PRESS (action==1) — execute once per press (edge-triggered)
				java.util.List<Module> snapshot = new java.util.ArrayList<>(this.modules);
				for (Module module : snapshot) {
					if (module.getKeybind() != key) continue;
					try {
						module.onKeyDown();
					} catch (Exception e) {
						// Isolate individual module failures — one broken keybind
						// must not crash the entire client.
						FableClient.LOGGER.error("[Fable] Keybind error: {} key={}", module.getName(), key, e);
					}
				}
			}
		}
	}

	public void onUpdate() {
		for (Module module : this.modules) {
			module.getHudAnimation().update(0.05);
		}
	}

	private void register(Module module) {
		module.addSetting(new KeybindSetting(module));
		this.modules.add(module);
		this.byName.put(module.getName().toLowerCase(java.util.Locale.ROOT), module);
		this.byCategory.computeIfAbsent(module.getCategory(), k -> new ArrayList<Module>()).add(module);
	}

	public List<Module> getModules() {
		return Collections.unmodifiableList(this.modules);
	}

	public List<Module> getModulesByCategory(Category category) {
		List<Module> cached = this.byCategory.get(category);
		if (cached == null) {
			return Collections.emptyList();
		}
		return Collections.unmodifiableList(cached);
	}

	public Module getByName(String name) {
		if (name == null) {
			return null;
		}
		return this.byName.get(name.toLowerCase(java.util.Locale.ROOT));
	}

}
