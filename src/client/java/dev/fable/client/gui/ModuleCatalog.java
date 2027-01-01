package dev.fable.client.gui;

import java.util.List;

/**
 * Exact module catalog ported from the old Aspirin client source:
 * module names, descriptions, categories, settings (types, defaults,
 * ranges, options), and default keybinds, in registration order.
 * Generated from the Aspirin sources; gameplay effects land later.
 */
public final class ModuleCatalog {

	public enum Category {
		ESP("ESP"), VISUAL("Visual"), WORLD("World"), RENDER("Render"), HUD("HUD"), THEME("Theme");

		public final String title;

		Category(String title) {
			this.title = title;
		}
	}

	public enum SettingKind { CHECKBOX, SLIDER, CYCLE, COLOR, TEXT, KEYBIND }

	public record SettingDef(SettingKind kind, String name, String desc, boolean boolDefault,
							   double sliderValue, double min, double max, double step, String suffix,
							   String[] options, int cycleDefault, int colorDefault,
							   String textDefault, int textMaxLength) {

		public static SettingDef check(String name, String desc, boolean def) {
			return new SettingDef(SettingKind.CHECKBOX, name, desc, def, 0.0, 0.0, 0.0, 0.0, "", null, 0, 0, "", 0);
		}

		public static SettingDef slider(String name, String desc, double value, double min, double max, double step, String suffix) {
			return new SettingDef(SettingKind.SLIDER, name, desc, false, value, min, max, step, suffix, null, 0, 0, "", 0);
		}

		public static SettingDef cycle(String name, String desc, String[] options, int def) {
			return new SettingDef(SettingKind.CYCLE, name, desc, false, 0.0, 0.0, 0.0, 0.0, "", options, def, 0, "", 0);
		}

		public static SettingDef color(String name, String desc, int def) {
			return new SettingDef(SettingKind.COLOR, name, desc, false, 0.0, 0.0, 0.0, 0.0, "", null, 0, def, "", 0);
		}

		public static SettingDef text(String name, String desc, String def, int maxLength) {
			return new SettingDef(SettingKind.TEXT, name, desc, false, 0.0, 0.0, 0.0, 0.0, "", null, 0, 0, def, maxLength);
		}

		public static SettingDef keybind() {
			return new SettingDef(SettingKind.KEYBIND, "Keybind", "Left-click to rebind, right-click to clear.", false, 0.0, 0.0, 0.0, 0.0, "", null, 0, 0, "", 0);
		}
	}

	public record ModuleDef(String name, String desc, Category category, int defaultKeybind, List<SettingDef> settings) {
	}

	public static final List<ModuleDef> CATALOG = List.of(
		new ModuleDef("Fullbright", "Lets you see everything as if it were daylight.", Category.VISUAL, 66, List.of(
			SettingDef.check("Fade", "Smoothly fade in and out.", true),
			SettingDef.keybind()
		)),
		new ModuleDef("Player ESP", "Shows where other players are, even through walls.", Category.ESP, -1, List.of(
			SettingDef.cycle("Style", "Boxes, tracers, or both.", new String[]{"Boxes", "Tracers", "Both"}, 2),
			SettingDef.cycle("Colors", "Distance colors, health colors, or friend/enemy.", new String[]{"Distance", "Health", "Friends"}, 0),
			SettingDef.cycle("Tracer Color", "Color of tracer lines (used in Static mode).", new String[]{"Default", "White", "Red", "Orange", "Yellow", "Green", "Aqua", "Blue", "Purple", "Pink", "Rainbow"}, 0),
			SettingDef.slider("Distance", "How far away players are highlighted.", 256.0, 32.0, 512.0, 16.0, " blocks"),
			SettingDef.check("Skip Friends", "Don't render ESP on friends (still tracked by Friends list).", false),
			SettingDef.cycle("ESP Color Mode", "Animation mode: Static, Rainbow, Gradient, Pulse, or Theme (follows active GUI theme).", new String[]{"Static", "Rainbow", "Gradient", "Pulse", "Theme"}, 0),
			SettingDef.color("ESP Static Color", "Color used in Static and Pulse modes.", -858940),
			SettingDef.color("ESP Gradient Start", "Start color for Gradient mode.", -858940),
			SettingDef.color("ESP Gradient End", "End color for Gradient mode.", -8607520),
			SettingDef.slider("ESP Speed", "Animation speed \u2014 full cycles per second.", 1.0, 0.1, 5.0, 0.1, "x"),
			SettingDef.slider("ESP Saturation", "Color saturation for Rainbow mode.", 80.0, 0.0, 100.0, 5.0, "%"),
			SettingDef.slider("ESP Brightness", "Color brightness for Rainbow mode.", 90.0, 0.0, 100.0, 5.0, "%"),
			SettingDef.slider("ESP Alpha", "Line opacity.", 75.0, 0.0, 100.0, 5.0, "%"),
			SettingDef.keybind()
		)),
		new ModuleDef("Mob ESP", "Outlines mobs through walls, color-coded by type.", Category.ESP, -1, List.of(
			SettingDef.cycle("Style", "Boxes, tracers, or both.", new String[]{"Boxes", "Tracers", "Both"}, 0),
			SettingDef.check("Hostiles", "Red boxes on hostile mobs.", true),
			SettingDef.check("Passives", "Green boxes on animals.", true),
			SettingDef.check("Villagers", "Aqua boxes on villagers.", true),
			SettingDef.slider("Distance", "How far away mobs are highlighted.", 64.0, 16.0, 256.0, 8.0, " blocks"),
			SettingDef.cycle("Tracer Color", "Legacy color of the tracer lines (only used when ESP Color Mode = Static).", new String[]{"Default", "White", "Red", "Orange", "Yellow", "Green", "Aqua", "Blue", "Purple", "Pink", "Rainbow"}, 0),
			SettingDef.cycle("ESP Color Mode", "Animation mode: Static, Rainbow, Gradient, Pulse, or Theme (follows active GUI theme).", new String[]{"Static", "Rainbow", "Gradient", "Pulse", "Theme"}, 0),
			SettingDef.color("ESP Static Color", "Color used in Static and Pulse modes.", -858940),
			SettingDef.color("ESP Gradient Start", "Start color for Gradient mode.", -858940),
			SettingDef.color("ESP Gradient End", "End color for Gradient mode.", -8607520),
			SettingDef.slider("ESP Speed", "Animation speed \u2014 full cycles per second.", 1.0, 0.1, 5.0, 0.1, "x"),
			SettingDef.slider("ESP Saturation", "Color saturation for Rainbow mode.", 80.0, 0.0, 100.0, 5.0, "%"),
			SettingDef.slider("ESP Brightness", "Color brightness for Rainbow mode.", 90.0, 0.0, 100.0, 5.0, "%"),
			SettingDef.slider("ESP Alpha", "Line opacity.", 75.0, 0.0, 100.0, 5.0, "%"),
			SettingDef.keybind()
		)),
		new ModuleDef("Nametags", "Extends nametag visibility range and reveals sneaking players.", Category.ESP, -1, List.of(
			SettingDef.slider("Range", "How far away name tags stay visible.", 128.0, 64.0, 256.0, 16.0, " blocks"),
			SettingDef.check("Sneaking Players", "Show sneaking players' name tags through walls too.", true),
			SettingDef.keybind()
		)),
		new ModuleDef("Storage ESP", "Outlines chests, spawners, beds and machines through walls.", Category.ESP, -1, List.of(
			SettingDef.cycle("Style", "Boxes, tracers, or both.", new String[]{"Boxes", "Tracers", "Both"}, 2),
			SettingDef.slider("Distance", "How far away storage is highlighted.", 96.0, 16.0, 256.0, 8.0, " blocks"),
			SettingDef.check("Spawners", "Highlight mob spawners - dungeons and farms.", true),
			SettingDef.check("Beds", "Highlight beds - someone sleeps here.", true),
			SettingDef.check("Machines", "Highlight furnaces, hoppers and dispensers too.", true),
			SettingDef.cycle("Tracer Color", "Legacy color of the tracer lines (only used when ESP Color Mode = Static).", new String[]{"Default", "White", "Red", "Orange", "Yellow", "Green", "Aqua", "Blue", "Purple", "Pink", "Rainbow"}, 0),
			SettingDef.cycle("ESP Color Mode", "Animation mode: Static, Rainbow, Gradient, Pulse, or Theme (follows active GUI theme).", new String[]{"Static", "Rainbow", "Gradient", "Pulse", "Theme"}, 0),
			SettingDef.color("ESP Static Color", "Color used in Static and Pulse modes.", -858940),
			SettingDef.color("ESP Gradient Start", "Start color for Gradient mode.", -858940),
			SettingDef.color("ESP Gradient End", "End color for Gradient mode.", -8607520),
			SettingDef.slider("ESP Speed", "Animation speed \u2014 full cycles per second.", 1.0, 0.1, 5.0, 0.1, "x"),
			SettingDef.slider("ESP Saturation", "Color saturation for Rainbow mode.", 80.0, 0.0, 100.0, 5.0, "%"),
			SettingDef.slider("ESP Brightness", "Color brightness for Rainbow mode.", 90.0, 0.0, 100.0, 5.0, "%"),
			SettingDef.slider("ESP Alpha", "Line opacity.", 75.0, 0.0, 100.0, 5.0, "%"),
			SettingDef.keybind()
		)),
		new ModuleDef("Chams", "Renders wireframe boxes around target entities, visible through walls.", Category.VISUAL, -1, List.of(
			SettingDef.cycle("Target", "Which entities to cham: Players, hostile mobs, or both.", new String[]{"Players", "Mobs", "Both"}, 0),
			SettingDef.slider("Range", "How far away chams apply.", 64.0, 16.0, 256.0, 8.0, " blocks"),
			SettingDef.check("Through Walls", "Render chams through terrain. Disable for a softer 'highlight' effect.", true),
			SettingDef.check("Show Self", "Cham yourself (useful for freecam screenshots).", false),
			SettingDef.keybind()
		)),
		new ModuleDef("No Weather", "Clear skies. Hides rain and thunder visually.", Category.VISUAL, -1, List.of(
			SettingDef.keybind()
		)),
		new ModuleDef("Custom Sky", "Replaces the sky with a configurable color.", Category.VISUAL, -1, List.of(
			SettingDef.cycle("Theme", "Sky color theme.", new String[]{"Midnight", "Storm", "Void", "Aurora", "Custom"}, 0),
			SettingDef.slider("Sky R", "Sky color red channel.", 10.0, 0.0, 255.0, 1.0, ""),
			SettingDef.slider("Sky G", "Sky color green channel.", 10.0, 0.0, 255.0, 1.0, ""),
			SettingDef.slider("Sky B", "Sky color blue channel.", 12.0, 0.0, 255.0, 1.0, ""),
			SettingDef.keybind()
		)),
		new ModuleDef("Item ESP", "Outlines dropped items through walls.", Category.ESP, -1, List.of(
			SettingDef.cycle("Style", "Boxes, tracers, or both.", new String[]{"Boxes", "Tracers", "Both"}, 0),
			SettingDef.slider("Distance", "How far away items are highlighted.", 48.0, 8.0, 128.0, 4.0, " blocks"),
			SettingDef.cycle("Tracer Color", "Legacy color of the tracer lines (only used when ESP Color Mode = Static).", new String[]{"Default", "White", "Red", "Orange", "Yellow", "Green", "Aqua", "Blue", "Purple", "Pink", "Rainbow"}, 0),
			SettingDef.cycle("ESP Color Mode", "Animation mode: Static, Rainbow, Gradient, Pulse, or Theme (follows active GUI theme).", new String[]{"Static", "Rainbow", "Gradient", "Pulse", "Theme"}, 0),
			SettingDef.color("ESP Static Color", "Color used in Static and Pulse modes.", -858940),
			SettingDef.color("ESP Gradient Start", "Start color for Gradient mode.", -858940),
			SettingDef.color("ESP Gradient End", "End color for Gradient mode.", -8607520),
			SettingDef.slider("ESP Speed", "Animation speed \u2014 full cycles per second.", 1.0, 0.1, 5.0, 0.1, "x"),
			SettingDef.slider("ESP Saturation", "Color saturation for Rainbow mode.", 80.0, 0.0, 100.0, 5.0, "%"),
			SettingDef.slider("ESP Brightness", "Color brightness for Rainbow mode.", 90.0, 0.0, 100.0, 5.0, "%"),
			SettingDef.slider("ESP Alpha", "Line opacity.", 75.0, 0.0, 100.0, 5.0, "%"),
			SettingDef.keybind()
		)),
		new ModuleDef("No Fog", "Removes distance fog for clear far sight.", Category.VISUAL, -1, List.of(
			SettingDef.check("Water", "See clearly underwater.", true),
			SettingDef.check("Lava", "See through lava.", false),
			SettingDef.check("Powder Snow", "See through powder snow.", false),
			SettingDef.check("Blindness", "Also remove blindness and darkness fog.", false),
			SettingDef.keybind()
		)),
		new ModuleDef("Zoom", "Smoothly zoom the camera in to scout far away.", Category.VISUAL, 67, List.of(
			SettingDef.slider("Factor", "How far to zoom in. 4x is a good scout mode.", 4.0, 2.0, 10.0, 0.5, "x"),
			SettingDef.cycle("Mode", "Hold the key to zoom, or toggle zoom on keypress.", new String[]{"Hold", "Toggle"}, 0),
			SettingDef.keybind()
		)),
		new ModuleDef("Trajectories", "Predicts the arc of thrown projectiles (pearls, snowballs, arrows, etc.).", Category.WORLD, -1, List.of(
			SettingDef.slider("Range", "How far to predict.", 200.0, 50.0, 500.0, 25.0, " blocks"),
			SettingDef.keybind()
		)),
		new ModuleDef("Crosshair", "Custom crosshair overlay.", Category.VISUAL, -1, List.of(
			SettingDef.cycle("Style", "Crosshair shape.", new String[]{"Dot", "Cross", "Circle", "None"}, 0),
			SettingDef.slider("Size", "How big the crosshair is.", 5.0, 1.0, 20.0, 1.0, " px"),
			SettingDef.slider("Thickness", "Line thickness.", 2.0, 1.0, 5.0, 1.0, " px"),
			SettingDef.keybind()
		)),
		new ModuleDef("Block Outline", "Outlines the block you're looking at with accent color.", Category.VISUAL, -1, List.of(
			SettingDef.slider("Thickness", "Outline thickness.", 2.0, 1.0, 5.0, 0.5, " px"),
			SettingDef.keybind()
		)),
		new ModuleDef("Waypoints", "Renders floating text + beam at saved coordinates. Press key to save current position.", Category.WORLD, 311, List.of(
			SettingDef.slider("Range", "How far to render waypoints.", 256.0, 32.0, 1024.0, 16.0, " blocks"),
			SettingDef.check("Beam", "Draw a vertical beam at each waypoint (visible from far away).", true),
			SettingDef.check("Distance", "Show distance to each waypoint in the label.", true),
			SettingDef.check("Through Walls", "Render waypoint text through walls.", true),
			SettingDef.keybind()
		)),
		new ModuleDef("Anti Blind", "Removes screen overlays from blindness, darkness, and nausea effects.", Category.VISUAL, -1, List.of(
			SettingDef.check("Blindness", "Remove blindness effect overlay.", true),
			SettingDef.check("Darkness", "Remove darkness effect overlay.", true),
			SettingDef.check("Nausea", "Remove nausea effect overlay.", false),
			SettingDef.keybind()
		)),
		new ModuleDef("No Boss Bar", "Hides the boss bar overlay (wither, dragon, etc.).", Category.VISUAL, -1, List.of(
			SettingDef.keybind()
		)),
		new ModuleDef("No Fire Overlay", "Removes the fire screen overlay when standing in fire or lava.", Category.VISUAL, -1, List.of(
			SettingDef.keybind()
		)),
		new ModuleDef("Search Blocks", "Search for specific block types within range.", Category.WORLD, -1, List.of(
			SettingDef.cycle("Target", "What block to search for.", new String[]{"Obsidian", "Chests", "Bedrock", "Spawners", "Diamond Ore", "Ancient Debris", "Netherrack (unnatural)"}, 0),
			SettingDef.slider("Range", "Block radius to scan.", 64.0, 16.0, 128.0, 8.0, " blocks"),
			SettingDef.slider("Max Results", "How many blocks to highlight at once.", 50.0, 10.0, 200.0, 10.0, ""),
			SettingDef.keybind()
		)),
		new ModuleDef("Trail Breadcrumbs", "Renders your recent path as visible breadcrumbs.", Category.WORLD, -1, List.of(
			SettingDef.slider("Trail Length", "How many breadcrumbs to keep.", 200.0, 50.0, 500.0, 10.0, ""),
			SettingDef.slider("Interval", "Drop a breadcrumb every N blocks moved.", 3.0, 1.0, 10.0, 0.5, " blocks"),
			SettingDef.keybind()
		)),
		new ModuleDef("Freecam", "Fly the camera around without moving your player.", Category.WORLD, 86, List.of(
			SettingDef.slider("Speed", "Camera fly speed, in blocks per tick.", 1.0, 0.25, 5.0, 0.25, " blocks"),
			SettingDef.check("Show Body", "Render your player where you left it.", true),
			SettingDef.keybind()
		)),
		new ModuleDef("Suspicious Chunks", "Highlights chunks with player activity (Evidence Engine)", Category.WORLD, -1, List.of(
			SettingDef.cycle("Mode", "Detection mode", new String[]{"Suspicious Blocks", "Dense BE", "All"}, 2),
			SettingDef.slider("Min Score", "Minimum score to highlight", 3.0, 1.0, 50.0, 1.0, ""),
			SettingDef.slider("Scan Radius", "Highlight radius (chunks); the engine scans independently", 4.0, 1.0, 8.0, 1.0, " chunks"),
			SettingDef.check("Show Score", "Display score numbers", true),
			SettingDef.slider("Fill Opacity", "Chunk fill transparency", 60.0, 0.0, 255.0, 1.0, ""),
			SettingDef.slider("Outline Opacity", "Chunk outline transparency", 180.0, 0.0, 255.0, 1.0, ""),
			SettingDef.keybind()
		)),
		new ModuleDef("Base Finder", "Finds player bases using the shared Evidence Engine", Category.WORLD, -1, List.of(
			SettingDef.slider("Range", "Chunk scan radius", 8.0, 2.0, 16.0, 1.0, " chunks"),
			SettingDef.slider("Min Score", "Minimum candidate score", 15.0, 5.0, 80.0, 1.0, ""),
			SettingDef.slider("Merge Distance", "How close candidates merge", 64.0, 16.0, 256.0, 8.0, " blocks"),
			SettingDef.check("Beacons", "Render beacons in-world", true),
			SettingDef.check("Show Evidence", "Show evidence breakdown on cards", false),
			SettingDef.check("Alerts", "Toast on new detection", true),
			SettingDef.keybind()
		)),
		new ModuleDef("Bypass", "ESP for block entities below deepslate level (loaded chunks)", Category.RENDER, -1, List.of(
			SettingDef.slider("Max Depth", "Minimum Y to scan (below this = flagged)", -64.0, -64.0, 320.0, 1.0, ""),
			SettingDef.slider("Min Depth", "Maximum Y to flag (above this = ignored)", 0.0, -64.0, 320.0, 1.0, ""),
			SettingDef.slider("Range", "Chunk radius to highlight", 8.0, 2.0, 16.0, 1.0, " chunks"),
			SettingDef.check("Storage Only", "Only flag storage blocks", false),
			SettingDef.check("Spawners", "Flag mob spawners", true),
			SettingDef.check("Labels", "Show block type labels", true),
			SettingDef.keybind()
		)),
		new ModuleDef("Light Finder", "Find artificial light below ground (feeds Evidence Engine)", Category.WORLD, -1, List.of(
			SettingDef.slider("Min Light", "Minimum luminance", 7.0, 1.0, 15.0, 1.0, ""),
			SettingDef.slider("Max Depth", "Minimum Y to flag", -64.0, -64.0, 320.0, 1.0, ""),
			SettingDef.slider("Min Depth", "Maximum Y to flag", 0.0, -64.0, 320.0, 1.0, ""),
			SettingDef.slider("Range", "Marker display radius", 6.0, 2.0, 12.0, 1.0, " chunks"),
			SettingDef.check("Show Markers", "Render light positions", true),
			SettingDef.check("Underground Only", "Only flag below Y=0", true),
			SettingDef.keybind()
		)),
		new ModuleDef("Player Tracker", "Logs player positions, alerts on TP/logout, predicts ender-pearl landings, captures TP packets.", Category.WORLD, -1, List.of(
			SettingDef.cycle("Tracking Mode", "Who to track: All / Watched / Friends / Whitelist.", new String[]{"All Players", "Watched Only", "Friends Only", "Whitelist"}, 0),
			SettingDef.check("Disappear Toasts", "Toast when a tracked player vanishes.", true),
			SettingDef.check("TP Toasts", "Toast when a player teleports (captured via packet sniffing).", true),
			SettingDef.check("Sound Alerts", "Play a sound when a WATCHED player TPs or vanishes.", true),
			SettingDef.cycle("Sound Type", "Which sound to play for TP alerts.", new String[]{"Enderman Teleport", "Experience Orb", "Bell", "None"}, 0),
			SettingDef.check("Auto Waypoint", "Auto-create a waypoint when a WATCHED player TPs (named after them).", false),
			SettingDef.check("Track Pearls", "Predict ender-pearl landing spots for tracked players.", true),
			SettingDef.check("Show Landings", "Render predicted pearl-landing markers in-world.", true),
			SettingDef.slider("Min TP Distance", "Minimum jump distance (blocks) to record as a TP.", 16.0, 8.0, 256.0, 8.0, " blocks"),
			SettingDef.slider("Max History", "Max sightings to keep per player.", 20.0, 5.0, 100.0, 5.0, ""),
			SettingDef.check("Log Movement", "Record regular position updates (not just TPs).", true),
			SettingDef.check("HUD Panel", "Show a live feed of recent events in the top-right corner.", true),
			SettingDef.slider("HUD Events", "Max events to show in the HUD panel.", 6.0, 2.0, 15.0, 1.0, ""),
			SettingDef.cycle("Remove Watched", "Select a watched player to remove.", new String[]{"(none)"}, 0),
			SettingDef.cycle("Remove Whitelist", "Select a whitelisted player to remove.", new String[]{"(none)"}, 0),
			SettingDef.check("Refresh Lists", "Re-read watched + whitelist from disk.", false),
			SettingDef.keybind()
		)),
		new ModuleDef("Chunk Refresh", "Reloads chunks without relogging. Workaround for 2b2t deepslate chunk-unload.", Category.WORLD, 325, List.of(
			SettingDef.check("Auto", "Auto-refresh every 60s while below Y=0 and moving.", false),
			SettingDef.keybind()
		)),
		new ModuleDef("Reach Display", "Shows your actual block/entity reach distance in the HUD.", Category.HUD, -1, List.of(
			SettingDef.keybind()
		)),
		new ModuleDef("Chunk Finder", "Scans for max-honey beehives and bee nests and marks them with a gold beacon.", Category.WORLD, -1, List.of(
			SettingDef.slider("Merge Radius", "Merge detections within this many blocks into one beacon.", 4.0, 1.0, 8.0, 1.0, " blocks"),
			SettingDef.check("Beacons", "Render a gold beam at detected hives.", true),
			SettingDef.check("Alerts", "Show a toast when a max-honey hive is detected.", true),
			SettingDef.keybind()
		)),
		new ModuleDef("Spawner Nametags", "Renders floating labels and rings around mob spawners.", Category.WORLD, -1, List.of(
			SettingDef.slider("Distance", "How far to scan for spawners.", 64.0, 16.0, 256.0, 16.0, " blocks"),
			SettingDef.check("Box", "Draw a 1-block box around each spawner.", true),
			SettingDef.check("Ring", "Draw a 16-block activation radius ring.", true),
			SettingDef.check("Label", "Render a floating label with the mob name.", true),
			SettingDef.check("Tracers", "Draw tracer lines from camera to spawners.", false),
			SettingDef.keybind()
		)),
		new ModuleDef("Watermark", "Top-left watermark showing brand, FPS, and active modules.", Category.HUD, -1, List.of(
			SettingDef.check("Custom Position", "Manually set X/Y position instead of auto-stacking.", false),
			SettingDef.slider("X", "Horizontal position.", 4.0, 0.0, 3000.0, 1.0, ""),
			SettingDef.slider("Y", "Vertical position.", 4.0, 0.0, 2000.0, 1.0, ""),
			SettingDef.check("Version", "Show the client version in the watermark.", true),
			SettingDef.check("FPS", "Show the current FPS.", true),
			SettingDef.check("Active Modules", "List enabled modules below the brand.", true),
			SettingDef.check("HUD Modules", "Include HUD-category modules in the list.", false),
			SettingDef.keybind()
		)),
		new ModuleDef("Active Modules", "Lists your enabled modules in the corner.", Category.HUD, -1, List.of(
			SettingDef.check("Custom Position", "Manually set X/Y position instead of auto-stacking.", false),
			SettingDef.slider("X", "Horizontal position.", 4.0, 0.0, 3000.0, 1.0, ""),
			SettingDef.slider("Y", "Vertical position.", 4.0, 0.0, 2000.0, 1.0, ""),
			SettingDef.check("Background", "Draw the dark band behind module names.", true),
			SettingDef.cycle("Sort", "How to order the module list.", new String[]{"Width", "Alphabetical"}, 0),
			SettingDef.check("HUD Modules", "Also list enabled HUD modules.", false),
			SettingDef.keybind()
		)),
		new ModuleDef("Coordinates", "Shows your position and the other dimension's.", Category.HUD, -1, List.of(
			SettingDef.check("Custom Position", "Manually set X/Y position instead of auto-stacking.", false),
			SettingDef.slider("X", "Horizontal position.", 4.0, 0.0, 3000.0, 1.0, ""),
			SettingDef.slider("Y", "Vertical position.", 4.0, 0.0, 2000.0, 1.0, ""),
			SettingDef.check("Biome", "Show the biome you're in.", true),
			SettingDef.slider("Scale", "Text size multiplier.", 1.0, 0.5, 3.0, 0.1, "x"),
			SettingDef.keybind()
		)),
		new ModuleDef("Ping", "Shows your latency to the server.", Category.HUD, -1, List.of(
			SettingDef.check("Custom Position", "Manually set X/Y position instead of auto-stacking.", false),
			SettingDef.slider("X", "Horizontal position.", 4.0, 0.0, 3000.0, 1.0, ""),
			SettingDef.slider("Y", "Vertical position.", 4.0, 0.0, 2000.0, 1.0, ""),
			SettingDef.slider("Scale", "Text size multiplier.", 1.0, 0.5, 3.0, 0.1, "x"),
			SettingDef.check("Color coded", "Green when good, red when unplayable.", true),
			SettingDef.check("Label", "Show the 'Ping' prefix before the number.", false),
			SettingDef.keybind()
		)),
		new ModuleDef("Coord Log", "Logs your coordinates to a file at regular intervals.", Category.HUD, -1, List.of(
			SettingDef.check("Custom Position", "Manually set X/Y position instead of auto-stacking.", false),
			SettingDef.slider("X", "Horizontal position.", 4.0, 0.0, 3000.0, 1.0, ""),
			SettingDef.slider("Y", "Vertical position.", 4.0, 0.0, 2000.0, 1.0, ""),
			SettingDef.slider("Interval", "Log coords every N seconds.", 30.0, 5.0, 120.0, 5.0, " s"),
			SettingDef.keybind()
		)),
		new ModuleDef("Render Dist", "Shows current render distance and coverage area.", Category.HUD, -1, List.of(
			SettingDef.check("Custom Position", "Manually set X/Y position instead of auto-stacking.", false),
			SettingDef.slider("X", "Horizontal position.", 4.0, 0.0, 3000.0, 1.0, ""),
			SettingDef.slider("Y", "Vertical position.", 4.0, 0.0, 2000.0, 1.0, ""),
			SettingDef.keybind()
		)),
		new ModuleDef("No Hurt Cam", "Removes the camera shake when you take damage.", Category.VISUAL, -1, List.of(
			SettingDef.keybind()
		)),
		new ModuleDef("No Vignette", "Removes the dark vignette overlay around screen edges.", Category.VISUAL, -1, List.of(
			SettingDef.keybind()
		)),
		new ModuleDef("Chunk Borders", "Renders beacon beams at chunk corners.", Category.WORLD, -1, List.of(
			SettingDef.keybind()
		)),
		new ModuleDef("Health Tags", "Shows entity health above their name tag.", Category.ESP, -1, List.of(
			SettingDef.keybind()
		)),
		new ModuleDef("Totem Counter", "Shows how many Totems of Undying you have.", Category.HUD, -1, List.of(
			SettingDef.check("Custom Position", "Manually set X/Y position instead of auto-stacking.", false),
			SettingDef.slider("X", "Horizontal position.", 4.0, 0.0, 3000.0, 1.0, ""),
			SettingDef.slider("Y", "Vertical position.", 4.0, 0.0, 2000.0, 1.0, ""),
			SettingDef.slider("Scale", "Text size multiplier.", 1.0, 0.5, 3.0, 0.1, "x"),
			SettingDef.keybind()
		)),
		new ModuleDef("Name Protect", "Replaces your username with 'You' in chat and nametags.", Category.ESP, -1, List.of(
			SettingDef.keybind()
		)),
		new ModuleDef("Name Hider", "Hides other players' nametags, replacing them with '***'.", Category.ESP, -1, List.of(
			SettingDef.keybind()
		)),
		new ModuleDef("Swing Speed", "Make the local arm swing animation slower or faster.", Category.RENDER, -1, List.of(
			SettingDef.slider("Swing Duration", "Arm swing duration in ticks. Vanilla = 6. Higher = slower swing.", 6.0, 1.0, 60.0, 1.0, " ticks"),
			SettingDef.keybind()
		)),
		new ModuleDef("No Glint", "Removes the enchantment glint from items.", Category.VISUAL, -1, List.of(
			SettingDef.keybind()
		)),
		new ModuleDef("No Particles", "Disables all particle effects for cleaner visuals and better FPS.", Category.VISUAL, -1, List.of(
			SettingDef.keybind()
		)),
		new ModuleDef("No Armor", "Hides other players' armor rendering.", Category.VISUAL, -1, List.of(
			SettingDef.keybind()
		)),
		new ModuleDef("Armor HUD", "Shows your armor pieces and durability on screen.", Category.HUD, -1, List.of(
			SettingDef.check("Custom Position", "Manually set X/Y position instead of auto-stacking.", false),
			SettingDef.slider("X", "Horizontal position.", 4.0, 0.0, 3000.0, 1.0, ""),
			SettingDef.slider("Y", "Vertical position.", 4.0, 0.0, 2000.0, 1.0, ""),
			SettingDef.keybind()
		)),
		new ModuleDef("Death Counter", "Tracks deaths in the current session.", Category.HUD, -1, List.of(
			SettingDef.check("Custom Position", "Manually set X/Y position instead of auto-stacking.", false),
			SettingDef.slider("X", "Horizontal position.", 4.0, 0.0, 3000.0, 1.0, ""),
			SettingDef.slider("Y", "Vertical position.", 4.0, 0.0, 2000.0, 1.0, ""),
			SettingDef.slider("Scale", "Text size multiplier.", 1.0, 0.5, 3.0, 0.1, "x"),
			SettingDef.keybind()
		)),
		new ModuleDef("Streamer Blocks", "Draggable cover blocks to hide screen info while streaming.", Category.HUD, 0, List.of(
			SettingDef.check("Custom Position", "Manually set X/Y position instead of auto-stacking.", false),
			SettingDef.slider("X", "Horizontal position.", 4.0, 0.0, 3000.0, 1.0, ""),
			SettingDef.slider("Y", "Vertical position.", 4.0, 0.0, 2000.0, 1.0, ""),
			SettingDef.color("Color", "Block fill color.", -15461354),
			SettingDef.slider("Opacity", "How opaque the blocks are.", 1.0, 0.3, 1.0, 0.05, ""),
			SettingDef.check("Borders", "Show borders on blocks (for editing).", true),
			SettingDef.keybind()
		)),
		new ModuleDef("Radar", "Circular minimap showing nearby players.", Category.HUD, -1, List.of(
			SettingDef.check("Custom Position", "Manually set X/Y position instead of auto-stacking.", false),
			SettingDef.slider("X", "Horizontal position.", 4.0, 0.0, 3000.0, 1.0, ""),
			SettingDef.slider("Y", "Vertical position.", 4.0, 0.0, 2000.0, 1.0, ""),
			SettingDef.slider("Range", "Detection radius in blocks.", 64.0, 16.0, 256.0, 16.0, " blocks"),
			SettingDef.slider("Size", "Radar diameter in pixels.", 60.0, 40.0, 120.0, 10.0, "px"),
			SettingDef.keybind()
		)),
		new ModuleDef("Staff Watch", "Track staff (auto-detected from tab ranks/symbols + manual names) and get alerted on join, leave, or vanish.", Category.HUD, -1, List.of(
			SettingDef.check("Custom Position", "Manually set X/Y position instead of auto-stacking.", false),
			SettingDef.slider("X", "Horizontal position.", 4.0, 0.0, 3000.0, 1.0, ""),
			SettingDef.slider("Y", "Vertical position.", 4.0, 0.0, 2000.0, 1.0, ""),
			SettingDef.cycle("Detect", "Auto-detect staff from tab ranks and symbols, from your names list, or both.", new String[]{"Auto + Names", "Auto", "Names"}, 0),
			SettingDef.text("Rank Keywords", "Rank words that mark staff in tab names/prefixes (comma-separated, case-insensitive).", "owner, co-owner, founder, admin, administrator, manager, developer, dev, sr-mod, srmod, mod, moderator, jr-mod, jrmod, trial-mod, helper, staff, support", 512),
			SettingDef.text("Staff Symbols", "Symbols in tab names that mark staff (DonutSMP uses coloured stars). Shown in their colour.", "\u2605\u2606\u2726\u2727\u2729\u272a\u272b\u272c\u272d\u272e\u272f\u2730\u2735\u2736\u2737\u2738\u2739\u273a\u2b50", 64),
			SettingDef.check("Alert", "Toast when a staff member comes online (DETECTED tone).", true),
			SettingDef.check("Toasts", "Show toast notifications on status change.", true),
			SettingDef.check("Vanish Alerts", "Alert when a watched player appears to be vanished.", true),
			SettingDef.check("Reload File", "Re-read aspirin-staff-watch.txt. Uncheck after.", false),
			SettingDef.cycle("Remove Player", "Select a player to remove from the watch list.", new String[]{"(none)"}, 0),
			SettingDef.keybind()
		)),
		new ModuleDef("Motion Blur", "Cinematic motion blur effect.", Category.RENDER, -1, List.of(
			SettingDef.slider("Strength", "Blur strength", 30.0, 5.0, 100.0, 5.0, "%"),
			SettingDef.check("FPS Compensated", "Keep blur consistent across framerates", true),
			SettingDef.check("Accent Tint", "Tint trails with theme accent", true),
			SettingDef.slider("Tint", "How strongly trails take the accent color", 30.0, 0.0, 100.0, 5.0, "%"),
			SettingDef.keybind()
		)),
		new ModuleDef("Spotify HUD", "Shows currently playing Spotify song.", Category.HUD, -1, List.of(
			SettingDef.check("Custom Position", "Manually set X/Y position instead of auto-stacking.", false),
			SettingDef.slider("X", "Horizontal position.", 4.0, 0.0, 3000.0, 1.0, ""),
			SettingDef.slider("Y", "Vertical position.", 4.0, 0.0, 2000.0, 1.0, ""),
			SettingDef.keybind()
		)),
		new ModuleDef("Region Map", "Renders the current server's region map (e.g. DonutSMP regions).", Category.HUD, -1, List.of(
			SettingDef.check("Custom Position", "Manually set X/Y position instead of auto-stacking.", false),
			SettingDef.slider("X", "Horizontal position.", 4.0, 0.0, 3000.0, 1.0, ""),
			SettingDef.slider("Y", "Vertical position.", 4.0, 0.0, 2000.0, 1.0, ""),
			SettingDef.slider("Opacity", "Background opacity of the region map.", 0.85, 0.0, 1.0, 0.05, "x"),
			SettingDef.check("Grid Lines", "Draw lines between cells.", true),
			SettingDef.check("Cell Numbers", "Show region index in each cell.", false),
			SettingDef.check("Legend", "Show the region type color legend.", true),
			SettingDef.keybind()
		)),
		new ModuleDef("Coord Snapper", "Copies the looked-at block or player coordinates to clipboard.", Category.HUD, 184, List.of(
			SettingDef.check("Custom Position", "Manually set X/Y position instead of auto-stacking.", false),
			SettingDef.slider("X", "Horizontal position.", 4.0, 0.0, 3000.0, 1.0, ""),
			SettingDef.slider("Y", "Vertical position.", 4.0, 0.0, 2000.0, 1.0, ""),
			SettingDef.cycle("Format", "Clipboard format for the copied coordinates.", new String[]{"X Y Z", "JSON", "Command"}, 0),
			SettingDef.cycle("Target", "Which coordinates to copy.", new String[]{"Looked-at Block", "Player"}, 0),
			SettingDef.check("Notify", "Show a toast when coordinates are copied.", true),
			SettingDef.keybind()
		)),
		new ModuleDef("Custom Colors", "Override the active theme's accent, primary, and background colors.", Category.THEME, -1, List.of(
			SettingDef.color("Custom Accent", "Override the active theme's accent color. Solid black = use preset.", -16777216),
			SettingDef.color("Custom Primary", "Override the active theme's primary color. Solid black = use preset.", -16777216),
			SettingDef.color("Custom Background", "Override the active theme's deep background color. Solid black = use preset.", -16777216),
			SettingDef.keybind()
		)),
		new ModuleDef("Sounds", "Control AspirinClient's custom UI sound effects.", Category.THEME, -1, List.of(
			SettingDef.check("Enabled", "Master toggle for all UI sounds.", true),
			SettingDef.slider("Volume", "Master volume for UI sounds.", 0.6, 0.0, 1.0, 0.05, ""),
			SettingDef.check("Toggle Sounds", "Chime when a module is enabled or disabled.", true),
			SettingDef.check("Click Sounds", "Soft click when GUI elements are clicked.", true),
			SettingDef.check("Toast Chimes", "Bell chime when a toast notification appears.", true),
			SettingDef.keybind()
		)),
		new ModuleDef("Font", "Switch the Aspirin Client UI font.", Category.THEME, -1, List.of(
			SettingDef.cycle("Font", "Which font to use for Aspirin Client UI text.", new String[]{"Minecraft", "Monocraft"}, 0),
			SettingDef.keybind()
		))
	);

	private ModuleCatalog() {
	}
}
