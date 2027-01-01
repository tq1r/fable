package dev.fable.client.util;

import dev.fable.client.FableClient;
import dev.fable.client.gui.HudEditor;
import dev.fable.client.module.Module;
import dev.fable.client.module.ModuleManager;
import dev.fable.client.module.settings.KeybindSetting;
import dev.fable.client.module.settings.Setting;
import dev.fable.client.modules.client.ThemeCustomColorsModule;
import dev.fable.client.modules.client.ThemePresetModule;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;

/**
 * Persistent client config (config/fable-client.json). Ported from the old
 * Aspirin client; snapshot shape is shared with {@link ConfigProfiles}.
 */
public final class Config {
	private static final Path CONFIG_DIR = Path.of("config", new String[0]);
	private static final Path CONFIG_FILE = Path.of("config", "fable-client.json");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private boolean seenWelcome;
	private String seenVersion = "";
	private boolean saveQueued;

	public synchronized boolean hasSeenWelcome() {
		return this.seenWelcome;
	}

	public synchronized void setSeenWelcome() {
		this.seenWelcome = true;
		this.scheduleSave();
	}

	public synchronized String getSeenVersion() {
		return this.seenVersion;
	}

	public synchronized void setSeenVersion(String version) {
		this.seenVersion = version;
		this.scheduleSave();
	}

	public synchronized boolean hasNewChangelog() {
		return !FableClient.VERSION.equals(this.seenVersion);
	}

	public void scheduleSave() {
		this.saveQueued = true;
	}

	public synchronized void tick() {
		if (this.saveQueued) {
			this.saveQueued = false;
			this.save();
		}
	}

	public synchronized void save() {
		try {
			if (Files.notExists(CONFIG_DIR, new LinkOption[0])) {
				Files.createDirectories(CONFIG_DIR, new FileAttribute[0]);
			}
			JsonObject root = this.toJson();
			// Write to a temp file then atomically move it into place — a crash or
			// power loss mid-write must never leave a half-written config behind.
			Path tmp = CONFIG_FILE.resolveSibling(CONFIG_FILE.getFileName() + ".tmp");
			String json = GSON.toJson((JsonElement) root);
			Files.writeString(tmp, (CharSequence) json, StandardCharsets.UTF_8,
					new java.nio.file.StandardOpenOption[] { java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.TRUNCATE_EXISTING, java.nio.file.StandardOpenOption.WRITE });
			try {
				Files.move(tmp, CONFIG_FILE, java.nio.file.StandardCopyOption.ATOMIC_MOVE, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
			} catch (java.nio.file.AtomicMoveNotSupportedException e) {
				Files.move(tmp, CONFIG_FILE, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException var9) {
			FableClient.LOGGER.error("Failed to save config", (Throwable) var9);
		}
	}

	/**
	 * Snapshot the full live config (module states, settings, HUD placements,
	 * GUI layout) into a JsonObject. Shared by {@link #save()} and the
	 * multi-profile store in {@code ConfigProfiles}.
	 */
	public synchronized JsonObject toJson() {
		JsonObject root = new JsonObject();
		root.addProperty("version", FableClient.VERSION);
		root.addProperty("welcome", Boolean.valueOf(this.seenWelcome));
		root.addProperty("seen_version", this.seenVersion);
		root.add("modules", (JsonElement) this.buildModulesJson());
		root.add("hud_positions", (JsonElement) HudEditor.savePositions());
		JsonObject guiJson = new JsonObject();
		FableClient.CLICK_GUI.save(guiJson);
		root.add("gui", (JsonElement) guiJson);
		// Theme state is persisted implicitly via the per-module save above:
		//  - one ThemePresetModule's enabled flag = active preset
		//  - CustomColorsModule's ColorSetting values = custom overrides
		// We still emit an empty "theme" object for backward-compat with
		// older Config.loaders that look for it.
		root.add("theme", (JsonElement) new JsonObject());
		return root;
	}

	/** Module states + settings as a JsonArray (shared by save + dirty checks). */
	public synchronized JsonArray buildModulesJson() {
		JsonArray modulesArray = new JsonArray();
		for (Module module : FableClient.MODULES.getModules()) {
			JsonObject moduleJson = new JsonObject();
			moduleJson.addProperty("name", module.getName());
			moduleJson.addProperty("enabled", Boolean.valueOf(module.isEnabled()));
			moduleJson.addProperty("keybind", (Number) module.getKeybind());
			moduleJson.addProperty("favorite", Boolean.valueOf(module.isFavorite()));
			if (!module.getSettings().isEmpty()) {
				JsonObject settingsJson = new JsonObject();
				for (Setting setting : module.getSettings()) {
					if (setting instanceof KeybindSetting) continue;
					settingsJson.addProperty(setting.getName(), setting.save());
				}
				moduleJson.add("settings", (JsonElement) settingsJson);
			}
			modulesArray.add((JsonElement) moduleJson);
		}
		return modulesArray;
	}

	/**
	 * Apply a parsed config payload to the live game state. Shared by
	 * {@link #load()} and the profile switcher. Never throws — individual
	 * bad entries are skipped with a warn so one bad profile can't wedge
	 * the client.
	 */
	public synchronized void applyJson(JsonObject root) {
		if (root == null) {
			return;
		}
		try {
			this.seenWelcome = root.has("welcome") && root.get("welcome").getAsBoolean();
			this.seenVersion = root.has("seen_version") ? root.get("seen_version").getAsString() : "";
			if (root.has("modules")) {
				for (JsonElement element : root.getAsJsonArray("modules")) {
					int savedKeybind;
					JsonObject moduleJson = element.getAsJsonObject();
					Module module = FableClient.MODULES.getByName(moduleJson.get("name").getAsString());
					if (module == null) continue;
					if (moduleJson.has("enabled")) {
						module.setEnabledSilently(moduleJson.get("enabled").getAsBoolean());
					}
					if (moduleJson.has("keybind") && (savedKeybind = moduleJson.get("keybind").getAsInt()) != -1) {
						// F8 (297) is a reserved global key — never allow it as a module keybind.
						if (savedKeybind == FableClient.HUD_EDIT_KEY) {
							FableClient.LOGGER.warn("[Config] Migrating keybind F8 (297) -> unbound for module '{}'", module.getName());
							module.setKeybind(-1);
						} else {
							module.setKeybind(savedKeybind);
						}
					}
					if (moduleJson.has("favorite")) {
						module.setFavorite(moduleJson.get("favorite").getAsBoolean());
					}
					if (!moduleJson.has("settings")) continue;
					JsonObject settingsJson = moduleJson.getAsJsonObject("settings");
					for (Setting setting : module.getSettings()) {
						if (setting instanceof KeybindSetting || !settingsJson.has(setting.getName())) continue;
						setting.load(settingsJson.get(setting.getName()).getAsString());
					}
				}
			}
			if (root.has("gui")) {
				FableClient.CLICK_GUI.load(root.getAsJsonObject("gui"));
			}
			if (root.has("hud_positions")) {
				HudEditor.loadPositions(root.getAsJsonObject("hud_positions"));
			}
			// Theme state is re-applied the same way as in load():
			ThemePresetModule.normalizeActivePreset();
			Module customColors = FableClient.MODULES.getByName("Custom Colors");
			if (customColors instanceof ThemeCustomColorsModule) {
				((ThemeCustomColorsModule) customColors).applyOverrides();
			}
		} catch (Exception e) {
			FableClient.LOGGER.error("[Config] applyJson failed — some settings may not have been applied", e);
		}
	}

	/** Count enabled modules in a modules JsonArray (for profile cards). */
	public static int countEnabled(JsonArray modules) {
		if (modules == null) return 0;
		int n = 0;
		for (JsonElement el : modules) {
			try {
				if (el.getAsJsonObject().has("enabled") && el.getAsJsonObject().get("enabled").getAsBoolean()) {
					n++;
				}
			} catch (Exception ignored) {
			}
		}
		return n;
	}

	public synchronized void load() {
		try {
			if (Files.notExists(CONFIG_FILE, new LinkOption[0])) {
				return;
			}
			JsonObject root = JsonParser.parseString((String) Files.readString(CONFIG_FILE, StandardCharsets.UTF_8)).getAsJsonObject();
			this.applyJson(root);
		} catch (Exception var11) {
			// Keep the corrupt file out of the way so the client starts with clean
			// defaults instead of failing the same way on every launch, forever.
			FableClient.LOGGER.error("Failed to load config — backing it up and starting fresh", (Throwable) var11);
			try {
				if (Files.exists(CONFIG_FILE, new LinkOption[0])) {
					Path corrupt = CONFIG_FILE.resolveSibling(CONFIG_FILE.getFileName() + ".corrupt");
					Files.move(CONFIG_FILE, corrupt, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
					FableClient.LOGGER.warn("[Config] corrupt config moved to {}", corrupt);
				}
			} catch (Exception moveEx) {
				FableClient.LOGGER.error("[Config] could not move corrupt config aside", moveEx);
			}
		}
	}

	public ModuleManager getModuleManager() {
		return FableClient.MODULES;
	}
}
