/*
 * Fable Client — named config profiles (the in-game "Configs" page).
 *
 * Profiles are complete config snapshots stored in config/fable-profiles/
 * as <slug>.json files. The file wraps the normal config payload with an
 * "fableProfile" metadata block, which Config.applyJson() safely ignores.
 *
 * Semantics (mirrors the reference UI):
 *   - "active" profile = the one your live config was last loaded from / saved
 *     to. Persisted in index.json.
 *   - Switching to a profile first auto-saves the current setup back into the
 *     currently active profile — edits are never silently lost.
 *   - "Save" overwrites the active profile with the live setup.
 *   - "Undo changes" reloads the active profile, discarding edits made since
 *     the last save.
 *   - "Save as new" snapshots the live setup into a fresh named profile.
 *   - Import reads config/fable-import.json (clipboard-free, file-based);
 *     Export writes config/fable-export-<slug>.json.
 *
 * Nothing here touches the network. All methods are synchronized and never
 * throw into the render loop — failures come back as result strings the UI
 * toasts.
 */
package dev.fable.client.util;

import dev.fable.client.FableClient;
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
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ConfigProfiles {
	private static final Path DIR = Path.of("config", "fable-profiles");
	private static final Path INDEX = DIR.resolve("index.json");
	private static final Path IMPORT_FILE = Path.of("config", "fable-import.json");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final int MAX_NAME = 24;

	private ConfigProfiles() {
	}

	/** Short-TTL caches so the render loop never hits the disk per frame. */
	private static final long CACHE_TTL_MS = 750L;
	private static long cacheStamp;
	private static List<Profile> cachedProfiles;
	private static String cachedActive;
	private static Boolean activeCacheValid;
	private static long dirtyStamp;
	private static int cachedDirty = -2;

	private static void invalidateCache() {
		cacheStamp = 0L;
		dirtyStamp = 0L;
		activeCacheValid = null;
	}

	public static final class Profile {
		public final String name;
		public final long createdMs;
		public final long modifiedMs;
		public final int enabledModules;
		public final int totalModules;
		public final Path file;

		Profile(String name, long createdMs, long modifiedMs, int enabledModules, int totalModules, Path file) {
			this.name = name;
			this.createdMs = createdMs;
			this.modifiedMs = modifiedMs;
			this.enabledModules = enabledModules;
			this.totalModules = totalModules;
			this.file = file;
		}
	}

	/** Result of an operation the UI surfaces as a toast. */
	public static final class Result {
		public final boolean ok;
		public final String message;
		public final boolean needsName;

		private Result(boolean ok, String message, boolean needsName) {
			this.ok = ok;
			this.message = message;
			this.needsName = needsName;
		}
		public static Result ok(String msg) { return new Result(true, msg, false); }
		public static Result err(String msg) { return new Result(false, msg, false); }
		public static Result needsName() { return new Result(false, "Name required", true); }
	}

	// -- queries ---------------------------------------------------------------

	/** All valid profiles on disk, sorted by last-modified (newest first). */
	public static synchronized List<Profile> list() {
		long now = System.currentTimeMillis();
		if (cachedProfiles != null && now - cacheStamp < CACHE_TTL_MS) {
			return cachedProfiles;
		}
		List<Profile> out = new ArrayList<Profile>();
		try {
			if (Files.notExists(DIR, new LinkOption[0])) {
				return out;
			}
			try (java.util.stream.Stream<Path> stream = Files.list(DIR)) {
				java.util.Iterator<Path> it = stream
						.filter(p -> p.getFileName().toString().endsWith(".json"))
						.filter(p -> !p.getFileName().toString().equals("index.json"))
						.iterator();
				while (it.hasNext()) {
					Profile p = readProfile(it.next());
					if (p != null) out.add(p);
				}
			}
		} catch (IOException e) {
			FableClient.LOGGER.warn("[Configs] Failed to list profiles", e);
		}
		out.sort(Comparator.comparingLong((Profile p) -> p.modifiedMs).reversed());
		cachedProfiles = out;
		cacheStamp = System.currentTimeMillis();
		return out;
	}

	public static synchronized String getActive() {
		long now = System.currentTimeMillis();
		if (activeCacheValid != null && activeCacheValid && now - cacheStamp < CACHE_TTL_MS) {
			return cachedActive;
		}
		try {
			if (Files.notExists(INDEX, new LinkOption[0])) return null;
			JsonObject idx = JsonParser.parseString(Files.readString(INDEX, StandardCharsets.UTF_8)).getAsJsonObject();
			String name = idx.has("active") && !idx.get("active").isJsonNull() ? idx.get("active").getAsString() : null;
			if (name == null) return null;
			// Active only counts if the file still exists.
			cachedActive = profileFileFor(name) != null ? name : null;
		} catch (Exception e) {
			cachedActive = null;
		}
		activeCacheValid = Boolean.TRUE;
		return cachedActive;
	}

	/**
	 * Number of modules whose serialized state differs between the live config
	 * and the active profile file. -1 when no profile is active (untracked
	 * setup — UI shows "Custom").
	 */
	public static synchronized int dirtyCount() {
		long now = System.currentTimeMillis();
		if (now - dirtyStamp < CACHE_TTL_MS) {
			return cachedDirty;
		}
		String active = getActive();
		if (active == null) {
			cachedDirty = -1;
			dirtyStamp = now;
			return -1;
		}
		try {
			JsonObject live = FableClient.CONFIG.toJson();
			Path file = profileFileFor(active);
			if (file == null) return -1;
			JsonObject saved = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
			cachedDirty = diffModules(live.getAsJsonArray("modules"), saved.getAsJsonArray("modules"));
		} catch (Exception e) {
			cachedDirty = -1;
		}
		dirtyStamp = now;
		return cachedDirty;
	}

	// -- mutations --------------------------------------------------------------

	/** Snapshot live config into a NEW named profile; becomes the active one. */
	public static synchronized Result saveAs(String rawName) {
		invalidateCache();
		String name = sanitizeName(rawName);
		if (name == null) {
			return Result.err("Name must be 1–" + MAX_NAME + " chars (letters, digits, - _)");
		}
		if (findByName(name) != null) {
			// Collision -> auto-suffix " 2", " 3", ...
			int i = 2;
			String candidate = null;
			boolean found = false;
			while (i < 100) {
				candidate = name + " " + i;
				if (candidate.length() > MAX_NAME) break;
				if (findByName(candidate) == null) { found = true; break; }
				i++;
			}
			if (!found || candidate == null) {
				return Result.err("A config named '" + name + "' already exists");
			}
			name = candidate;
		}
		Result r = writeProfile(name, 0L);
		if (r.ok) {
			setActive(name);
		}
		return r;
	}

	/** Overwrite the active profile with the live config. */
	public static synchronized Result saveActive() {
		invalidateCache();
		String active = getActive();
		if (active == null) {
			return Result.needsName();
		}
		Profile existing = findByName(active);
		long created = existing != null ? existing.createdMs : 0L;
		Result r = writeProfile(active, created);
		if (!r.ok) {
			return r;
		}
		return Result.ok("Saved to '" + active + "'");
	}

	/**
	 * Switch to the given profile. Auto-saves the current setup into the
	 * previously active profile first (never loses edits), then applies the
	 * target.
	 */
	public static synchronized Result switchTo(String name) {
		invalidateCache();
		String safe = sanitizeName(name);
		if (safe == null) {
			return Result.err("Unknown config '" + name + "'");
		}
		Profile target = findByName(safe);
		if (target == null) {
			return Result.err("Config '" + name + "' not found");
		}
		String active = getActive();
		if (active != null && !active.equalsIgnoreCase(safe)) {
			Profile existing = findByName(active);
			writeProfile(active, existing != null ? existing.createdMs : 0L); // best-effort autosave
		}
		try {
			JsonObject root = JsonParser.parseString(Files.readString(target.file, StandardCharsets.UTF_8)).getAsJsonObject();
			// Strip the profile wrapper before handing to Config.
			root.remove("fableProfile");
			FableClient.CONFIG.applyJson(root);
			FableClient.CONFIG.scheduleSave();
			setActive(safe);
			return Result.ok("Switched to '" + safe + "'");
		} catch (Exception e) {
			FableClient.LOGGER.error("[Configs] Failed to switch to profile '{}'", safe, e);
			return Result.err("Could not load '" + safe + "' — file corrupt?");
		}
	}

	/** Reload the active profile, discarding unsaved edits. */
	public static synchronized Result undoChanges() {
		invalidateCache();
		String active = getActive();
		if (active == null) {
			return Result.err("No active profile to revert to");
		}
		Profile target = findByName(active);
		if (target == null) {
			return Result.err("Active profile file missing");
		}
		try {
			JsonObject root = JsonParser.parseString(Files.readString(target.file, StandardCharsets.UTF_8)).getAsJsonObject();
			root.remove("fableProfile");
			FableClient.CONFIG.applyJson(root);
			FableClient.CONFIG.scheduleSave();
			return Result.ok("Reverted to saved '" + active + "'");
		} catch (Exception e) {
			return Result.err("Could not revert — file corrupt?");
		}
	}

	/** Delete a profile file. If it was active, the live setup keeps running untracked. */
	public static synchronized Result delete(String name) {
		invalidateCache();
		Profile target = findByName(name);
		if (target == null) {
			return Result.err("Config '" + name + "' not found");
		}
		try {
			Files.deleteIfExists(target.file);
			String active = getActive();
			if (active != null && active.equalsIgnoreCase(name)) {
				setActive(null);
			}
			return Result.ok("Deleted '" + name + "'");
		} catch (IOException e) {
			return Result.err("Could not delete '" + name + "'");
		}
	}

	/** Write the profile to config/fable-export-<slug>.json; returns the path string. */
	public static synchronized Result export(String name) {
		Profile target = findByName(name);
		if (target == null) {
			return Result.err("Config '" + name + "' not found");
		}
		try {
			Path out = Path.of("config", "fable-export-" + slugify(target.name) + ".json");
			Files.copy(target.file, out, StandardCopyOption.REPLACE_EXISTING);
			return Result.ok("Exported to " + out.toString().replace('\\', '/'));
		} catch (IOException e) {
			return Result.err("Export failed for '" + name + "'");
		}
	}

	/** Import config/fable-import.json as a new profile. */
	public static synchronized Result importFromFile() {
		invalidateCache();
		if (Files.notExists(IMPORT_FILE, new LinkOption[0])) {
			return Result.err("Drop a config JSON at config/fable-import.json, then click Import");
		}
		try {
			String raw = Files.readString(IMPORT_FILE, StandardCharsets.UTF_8);
			JsonObject root = JsonParser.parseString(raw).getAsJsonObject();
			if (!root.has("modules") || !root.get("modules").isJsonArray()) {
				return Result.err("That file isn't a Fable config (missing modules)");
			}
			String name = null;
			if (root.has("fableProfile")) {
				JsonObject meta = root.getAsJsonObject("fableProfile");
				if (meta.has("name")) name = meta.get("name").getAsString();
			}
			if (name == null || sanitizeName(name) == null) {
				name = "Imported " + (System.currentTimeMillis() % 100000);
			}
			// Import straight from the file contents so we don't mutate live state.
			String safe = sanitizeName(name);
			String unique = safe;
			int i = 2;
			while (findByName(unique) != null) {
				unique = safe + " " + i;
				i++;
			}
			root.remove("fableProfile");
			ensureDir();
			Path file = DIR.resolve(slugify(unique) + ".json");
			writeWrapped(file, unique, 0L, root);
			setActive(unique);
			FableClient.CONFIG.applyJson(root);
			FableClient.CONFIG.scheduleSave();
			return Result.ok("Imported '" + unique + "'");
		} catch (Exception e) {
			FableClient.LOGGER.error("[Configs] Import failed", e);
			return Result.err("Import failed — not a valid config JSON");
		}
	}

	// -- internals ---------------------------------------------------------------

	private static Result writeProfile(String name, long createdMs) {
		try {
			ensureDir();
			Path file = DIR.resolve(slugify(name) + ".json");
			JsonObject root = FableClient.CONFIG.toJson();
			long created = createdMs > 0 ? createdMs : System.currentTimeMillis();
			writeWrapped(file, name, created, root);
			return Result.ok("Saved '" + name + "'");
		} catch (IOException e) {
			FableClient.LOGGER.error("[Configs] Failed to write profile '{}'", name, e);
			return Result.err("Could not save '" + name + "'");
		}
	}

	private static void writeWrapped(Path file, String name, long createdMs, JsonObject payload) throws IOException {
		JsonObject wrapped = payload.deepCopy();
		JsonObject meta = new JsonObject();
		meta.addProperty("name", name);
		meta.addProperty("created", createdMs);
		meta.addProperty("modified", System.currentTimeMillis());
		wrapped.add("fableProfile", meta);
		Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
		Files.writeString(tmp, GSON.toJson(wrapped), StandardCharsets.UTF_8,
				StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
		try {
			Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
		} catch (java.nio.file.AtomicMoveNotSupportedException e) {
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	private static Profile readProfile(Path file) {
		try {
			JsonObject root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
			String name = null;
			long created = 0L, modified = Files.getLastModifiedTime(file).toMillis();
			if (root.has("fableProfile")) {
				JsonObject meta = root.getAsJsonObject("fableProfile");
				if (meta.has("name")) name = meta.get("name").getAsString();
				if (meta.has("created")) created = meta.get("created").getAsLong();
				if (meta.has("modified")) modified = meta.get("modified").getAsLong();
			}
			if (name == null || name.isEmpty()) {
				String fn = file.getFileName().toString();
				name = fn.substring(0, fn.length() - ".json".length());
			}
			JsonArray modules = root.has("modules") ? root.getAsJsonArray("modules") : new JsonArray();
			int total = modules.size();
			int enabled = Config.countEnabled(modules);
			return new Profile(name, created, modified, enabled, total, file);
		} catch (Exception e) {
			FableClient.LOGGER.warn("[Configs] Skipping unreadable profile {}", file.getFileName());
			return null;
		}
	}

	private static Profile findByName(String name) {
		for (Profile p : list()) {
			if (p.name.equalsIgnoreCase(name)) return p;
		}
		return null;
	}

	private static Path profileFileFor(String name) {
		for (Profile p : list()) {
			if (p.name.equalsIgnoreCase(name)) return p.file;
		}
		return null;
	}

	private static void setActive(String name) {
		try {
			ensureDir();
			JsonObject idx = new JsonObject();
			if (name == null) {
				idx.add("active", com.google.gson.JsonNull.INSTANCE);
			} else {
				idx.addProperty("active", name);
			}
			Files.writeString(INDEX, GSON.toJson(idx), StandardCharsets.UTF_8,
					StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
		} catch (IOException e) {
			FableClient.LOGGER.warn("[Configs] Could not write index.json", e);
		}
	}

	private static void ensureDir() throws IOException {
		if (Files.notExists(DIR, new LinkOption[0])) {
			Files.createDirectories(DIR);
		}
	}

	/** Module-by-module JSON diff between live and saved modules arrays. */
	private static int diffModules(JsonArray live, JsonArray saved) {
		if (live == null || saved == null) return -1;
		Map<String, String> savedMap = new LinkedHashMap<String, String>();
		for (JsonElement el : saved) {
			try {
				savedMap.put(el.getAsJsonObject().get("name").getAsString(), el.toString());
			} catch (Exception ignored) {
			}
		}
		int diff = 0;
		for (JsonElement el : live) {
			try {
				String key = el.getAsJsonObject().get("name").getAsString();
				String s = savedMap.remove(key);
				if (s == null || !s.equals(el.toString())) {
					diff++;
				}
			} catch (Exception ignored) {
			}
		}
		diff += savedMap.size();
		return diff;
	}

	/** Display-safe name: trim, strip control chars, max length, printable only. */
	public static String sanitizeName(String raw) {
		if (raw == null) return null;
		StringBuilder sb = new StringBuilder();
		for (char c : raw.trim().toCharArray()) {
			if (c >= 32 && c < 127) sb.append(c);
		}
		String name = sb.toString().replaceAll("\\s{2,}", " ").trim();
		if (name.isEmpty() || name.length() > MAX_NAME) return null;
		return name;
	}

	/** Filesystem-safe slug for the profile filename. */
	public static String slugify(String name) {
		String s = name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9-_]+", "-");
		s = s.replaceAll("-{2,}", "-").replaceAll("^-|-$", "");
		return s.isEmpty() ? "profile" : s;
	}
}
