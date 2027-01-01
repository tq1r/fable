package dev.fable.client.gui;

import dev.fable.client.FableClient;
import dev.fable.client.gui.nano.NanoHook;
import dev.fable.client.gui.nano.NanoUi;

import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Fable's Right Shift GUI, rebuilt in the exact visual style of the old
 * Aspirin client (warm monochrome theme, Monocraft font, pill toggles,
 * floating settings panel - see ThemePalette/ModuleCatalog, ported from
 * the Aspirin sources) on top of Fable's own window layout: sidebar
 * sections, header with search, category tabs, module card grid.
 *
 * <p>Rendering is NanoVG at the front-buffer swap (see NanoHook) in a
 * fixed 1560x860 design space; when NanoVG cannot draw (e.g. Vulkan
 * backend) the same layout is drawn via GuiGraphics instead. Module
 * toggles, settings, keybinds and theme switching are live GUI state;
 * gameplay effects land with the module ports.</p>
 */
public class FableScreen extends Screen {
	// Design canvas (logical px before window scaling).
	private static final float DW = 1560.0f;
	private static final float DH = 860.0f;
	private static final float RADIUS = 16.0f;

	private static final float SIDEBAR_W = 268.0f;
	private static final float CONTENT_X = SIDEBAR_W + 28.0f;
	private static final float CONTENT_RIGHT = DW - 28.0f;
	private static final float CONTENT_W = CONTENT_RIGHT - CONTENT_X;

	private static final float HEADER_Y = 24.0f;
	private static final float HEADER_H = 44.0f;
	private static final float TAB_Y = 92.0f;
	private static final float GRID_Y0 = 140.0f;
	private static final float GRID_BOTTOM = DH - 24.0f;
	private static final float CARD_GAP = 20.0f;
	private static final float CARD_W = (CONTENT_W - CARD_GAP * 3.0f) / 4.0f;
	private static final float CARD_H = 176.0f;

	// Aspirin-exact component constants (from AspirinPanel/SettingRenderer).
	private static final int PILL_TRACK_OFF = -12827319;
	private static final int TOGGLE_OFF = -14341072;
	private static final int CYCLE_BG = -14341072;
	private static final int TEXT_EMPTY_BG = -15066598;
	private static final int PICKER_BG = -266724834;
	private static final int ROW_HOVER_TINT = 0x0AFFFFFF;
	private static final int DIM_BG = 0x99000000;
	private static final int[] COLOR_PRESETS = {
		-1448488, -924474, -4608620, -4621976, -7381676, -4150880,
		-9603976, -7300710, -10127494, -8878978, -7891841, -1513502
	};

	// Settings panel geometry (Aspirin SettingsPanel scaled ~2x into design px).
	private static final float PANEL_W = 470.0f;
	private static final float PANEL_X = DW - PANEL_W - 24.0f;
	private static final float PANEL_Y = 24.0f;
	private static final float PANEL_HEADER_H = 54.0f;
	private static final float PANEL_SUB_H = 66.0f;
	private static final float PANEL_PAD_X = 18.0f;
	private static final float SETTINGS_ROW_H = 44.0f;
	private static final float SETTINGS_DIVIDER_GAP = 8.0f;

	private enum Section {
		MODULES("Mods"),
		PROFILES("Profiles"),
		FRIENDS("Friends"),
		KEYBINDS("Keybinds"),
		WAYPOINTS("Waypoints"),
		GENERAL("General"),
		EDIT_HUD("Edit HUD");

		final String title;

		Section(String title) {
			this.title = title;
		}
	}

	private enum Tab {
		ALL("All", null, 84.0f),
		FAVORITES("Favorites", null, 132.0f),
		ESP("ESP", ModuleCatalog.Category.ESP, 78.0f),
		VISUAL("Visual", ModuleCatalog.Category.VISUAL, 106.0f),
		WORLD("World", ModuleCatalog.Category.WORLD, 106.0f),
		RENDER("Render", ModuleCatalog.Category.RENDER, 118.0f),
		HUD("HUD", ModuleCatalog.Category.HUD, 82.0f),
		THEME("Theme", ModuleCatalog.Category.THEME, 108.0f);

		final String title;
		final ModuleCatalog.Category category;
		final float width;

		Tab(String title, ModuleCatalog.Category category, float width) {
			this.title = title;
			this.category = category;
			this.width = width;
		}
	}

	private enum SortMode {
		RECOMMENDED("Recommended order"),
		NAME("Name A-Z"),
		RECENT("Recently used");

		final String label;

		SortMode(String label) {
			this.label = label;
		}
	}

	private enum FocusBox { NONE, SIDEBAR, HEADER }

	private record Transform(float logicalW, float logicalH, float pixelRatio, float scale,
							 float offX, float offY, int fbW, int fbH, int guiW, int guiH) {
	}

	private record Rect(float x, float y, float w, float h) {
		boolean contains(double mx, double my) {
			return mx >= x && mx <= x + w && my >= y && my <= y + h;
		}
	}

	private record CardRect(ModuleState module, float x, float y) {
	}

	private record TabRect(Tab tab, float x, float w) {
	}

	// ------------------------------------------------------------ state

	private static final class SettingState {
		final ModuleCatalog.SettingDef def;
		boolean checked;
		double slider;
		int cycle;
		int color;
		String text = "";

		SettingState(ModuleCatalog.SettingDef def) {
			this.def = def;
			this.checked = def.boolDefault();
			this.slider = def.sliderValue();
			this.cycle = Math.max(0, Math.min(def.options() != null ? def.options().length - 1 : 0, def.cycleDefault()));
			this.color = def.colorDefault();
			this.text = def.textDefault() == null ? "" : def.textDefault();
		}

		void setSlider(double value) {
			double step = this.def.step() > 0 ? this.def.step() : 1.0;
			double snapped = Math.round((value - this.def.min()) / step) * step + this.def.min();
			this.slider = Math.max(this.def.min(), Math.min(this.def.max(), snapped));
		}

		void setSliderByFraction(double fraction) {
			double f = Math.max(0.0, Math.min(1.0, fraction));
			setSlider(this.def.min() + (this.def.max() - this.def.min()) * f);
		}

		double fraction() {
			double range = this.def.max() - this.def.min();
			return range <= 0 ? 0.0 : Math.max(0.0, Math.min(1.0, (this.slider - this.def.min()) / range));
		}

		String displayValue() {
			return this.def.step() >= 1.0
				? String.format(Locale.ROOT, "%.0f%s", this.slider, this.def.suffix())
				: String.format(Locale.ROOT, "%.1f%s", this.slider, this.def.suffix());
		}

		String cycleValue() {
			String[] opts = this.def.options();
			return opts == null || opts.length == 0 ? "" : opts[this.cycle];
		}
	}

	private static final class ModuleState {
		final ModuleCatalog.ModuleDef def;
		final List<SettingState> settings = new ArrayList<>();
		boolean enabled;
		boolean favorite;
		int keybind;
		double toggleAnim;
		double hoverAnim;

		ModuleState(ModuleCatalog.ModuleDef def) {
			this.def = def;
			this.keybind = def.defaultKeybind();
			for (ModuleCatalog.SettingDef s : def.settings()) {
				this.settings.add(new SettingState(s));
			}
		}

		String name() {
			return this.def.name();
		}
	}

	/** Key display names, mirroring Aspirin's KeyNames. */
	private static final class KeyNames {
		private static final Map<Integer, String> SPECIAL = Map.ofEntries(
			Map.entry(-1, ""), Map.entry(32, "Space"), Map.entry(340, "LShift"), Map.entry(344, "RShift"),
			Map.entry(341, "LCtrl"), Map.entry(345, "RCtrl"), Map.entry(342, "LAlt"), Map.entry(346, "RAlt"),
			Map.entry(258, "Tab"), Map.entry(280, "Caps"), Map.entry(257, "Enter"), Map.entry(256, "Esc"),
			Map.entry(259, "Back"), Map.entry(265, "Up"), Map.entry(264, "Down"), Map.entry(263, "Left"),
			Map.entry(262, "Right"), Map.entry(266, "PgUp"), Map.entry(267, "PgDn"), Map.entry(268, "Home"),
			Map.entry(269, "End"), Map.entry(260, "Ins"), Map.entry(261, "Del"), Map.entry(96, "`"),
			Map.entry(45, "-"), Map.entry(61, "="), Map.entry(91, "["), Map.entry(93, "]"),
			Map.entry(59, ";"), Map.entry(39, "'"), Map.entry(44, ","), Map.entry(46, "."),
			Map.entry(47, "/"), Map.entry(92, "\\"), Map.entry(334, "Numpad+"), Map.entry(333, "Numpad-"),
			Map.entry(332, "Numpad*"), Map.entry(331, "Numpad/"));

		static String getKeyName(int key) {
			String special = SPECIAL.get(key);
			if (special != null) {
				return special;
			}
			if (key >= 48 && key <= 57) {
				return String.valueOf((char) key);
			}
			if (key >= 65 && key <= 90) {
				return String.valueOf((char) key);
			}
			return key >= 290 && key <= 314 ? "F" + (key - 290 + 1) : "Key" + key;
		}
	}

	private final List<ModuleState> modules = new ArrayList<>();
	private Section section = Section.MODULES;
	private Tab tab = Tab.ALL;
	private SortMode sortMode = SortMode.RECOMMENDED;
	private String query = "";
	private FocusBox focus = FocusBox.NONE;

	private double scrollTarget;
	private double scroll;
	private double panelScrollTarget;
	private double panelScroll;
	private double panelAnim;

	private final List<String> recent = new ArrayList<>();
	private final Deque<Section> backStack = new ArrayDeque<>();
	private final Deque<Section> fwdStack = new ArrayDeque<>();

	private ModuleState settingsModule;
	private SettingState draggedSlider;
	private SettingState colorPickerFor;
	private SettingState textEdit;
	private ModuleState bindingModule;

	private int lastMouseGuiX;
	private int lastMouseGuiY;
	private float mouseX = -1000.0f;
	private float mouseY = -1000.0f;
	private long lastFrameNanos;

	public FableScreen() {
		super(Component.literal("Fable Client"));
		for (ModuleCatalog.ModuleDef def : ModuleCatalog.CATALOG) {
			this.modules.add(new ModuleState(def));
		}
	}

	private static ThemePalette.Palette pal() {
		return ThemePalette.current();
	}

	private static int withAlpha(int argb, double alpha) {
		return ThemePalette.withAlpha(argb, (int) Math.round(255.0 * Math.max(0.0, Math.min(1.0, alpha))));
	}

	// ------------------------------------------------------------ vanilla Screen plumbing

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		// NanoVG normally draws later, at the front-buffer swap (see NanoHook),
		// and the GuiGraphics fallback draws here when NanoVG cannot (no GL
		// context, e.g. Vulkan backend, or the swap hooks never fire).
		this.lastMouseGuiX = mouseX;
		this.lastMouseGuiY = mouseY;
		Transform t = computeTransform();
		this.mouseX = (float) toDesignX(mouseX, t);
		this.mouseY = (float) toDesignY(mouseY, t);
		tickAnimations();
		boolean nanoUnavailable = !NanoUi.glContextAvailable() || NanoUi.get().isUnavailable();
		boolean hookSilent = System.currentTimeMillis() - NanoHook.lastDrawMillis() > 1000L;
		if (nanoUnavailable || hookSilent) {
			drawFallback(graphics);
		}
	}

	@Override
	public void onClose() {
		this.minecraft.setScreen(null);
	}

	private void tickAnimations() {
		long now = System.nanoTime();
		double dt = this.lastFrameNanos == 0L ? 0.016 : (now - this.lastFrameNanos) / 1_000_000_000.0;
		this.lastFrameNanos = now;
		if (dt < 0.0) dt = 0.0;
		if (dt > 0.1) dt = 0.1;

		double scrollFactor = 1.0 - Math.exp(-15.0 * dt);
		this.scroll += (this.scrollTarget - this.scroll) * scrollFactor;
		if (Math.abs(this.scrollTarget - this.scroll) < 0.5) {
			this.scroll = this.scrollTarget;
		}
		this.panelScroll += (this.panelScrollTarget - this.panelScroll) * scrollFactor;
		if (Math.abs(this.panelScrollTarget - this.panelScroll) < 0.5) {
			this.panelScroll = this.panelScrollTarget;
		}
		double panelFactor = 1.0 - Math.exp(-12.0 * dt);
		this.panelAnim += ((this.settingsModule != null ? 1.0 : 0.0) - this.panelAnim) * panelFactor;
		if (Math.abs(this.panelAnim - (this.settingsModule != null ? 1.0 : 0.0)) < 0.01) {
			this.panelAnim = this.settingsModule != null ? 1.0 : 0.0;
		}

		// Hover targets for module cards/rows in the current view.
		java.util.Set<ModuleState> hovered = new java.util.HashSet<>();
		if (this.section == Section.MODULES && this.tab != Tab.THEME) {
			for (CardRect card : cardRects(filteredModules())) {
				if (inside(this.mouseX, this.mouseY, card.x(), card.y(), CARD_W, CARD_H)) {
					hovered.add(card.module());
				}
			}
		} else if (this.section == Section.MODULES) {
			for (ModuleState m : themeTabModules()) {
				Rect r = themeModuleRowRect(m);
				if (r != null && r.contains(this.mouseX, this.mouseY)) {
					hovered.add(m);
				}
			}
		} else if (this.section == Section.KEYBINDS) {
			for (ModuleState m : filteredModules()) {
				Rect r = keybindRowRect(m);
				if (r.contains(this.mouseX, this.mouseY)) {
					hovered.add(m);
				}
			}
		}

		double toggleFactor = 1.0 - Math.exp(-14.0 * dt);
		double hoverFactor = 1.0 - Math.exp(-12.0 * dt);
		for (ModuleState m : this.modules) {
			double target = m.enabled ? 1.0 : 0.0;
			m.toggleAnim += (target - m.toggleAnim) * toggleFactor;
			if (Math.abs(target - m.toggleAnim) < 0.005) {
				m.toggleAnim = target;
			}
			double hTarget = hovered.contains(m) ? 1.0 : 0.0;
			m.hoverAnim += (hTarget - m.hoverAnim) * hoverFactor;
			if (Math.abs(hTarget - m.hoverAnim) < 0.005) {
				m.hoverAnim = hTarget;
			}
		}

		// Slider drag polling (mouseDragged signatures avoided): while the
		// left button stays held, keep pushing the dragged slider.
		if (this.draggedSlider != null) {
			boolean held = false;
			try {
				long handle = Minecraft.getInstance().getWindow().handle();
				held = handle != 0L && GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
			} catch (Throwable ignored) {
				held = false;
			}
			if (held) {
				Rect track = sliderTrackRect(this.draggedSlider);
				if (track != null && track.w() > 0) {
					this.draggedSlider.setSliderByFraction((this.mouseX - track.x()) / track.w());
				}
			} else {
				this.draggedSlider = null;
			}
		}
	}

	// ------------------------------------------------------------ input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int button = event.button();
		Transform t = computeTransform();
		double mx = toDesignX(event.x(), t);
		double my = toDesignY(event.y(), t);
		this.mouseX = (float) mx;
		this.mouseY = (float) my;

		// While binding a key, any click cancels the capture.
		if (this.bindingModule != null) {
			this.bindingModule = null;
			return true;
		}

		// Settings panel first (it floats above everything else).
		if (this.settingsModule != null && panelRect().contains(mx, my)) {
			return handleSettingsClick(mx, my, button);
		}
		if (this.settingsModule != null) {
			closeSettings();
			// fall through: the click also acts on what is underneath
		}

		// Sidebar search.
		if (button == 0 && inside(mx, my, sidebarSearchRect())) {
			this.focus = FocusBox.SIDEBAR;
			return true;
		}
		// Sidebar navigation.
		for (Section s : Section.values()) {
			if (button == 0 && inside(mx, my, navRect(s))) {
				navigate(s);
				return true;
			}
		}
		// Sidebar user card: no action.
		if (inside(mx, my, 14.0f, DH - 140.0f, SIDEBAR_W - 28.0f, 64.0f)) {
			return true;
		}

		// Header (content area).
		boolean inContent = mx >= CONTENT_X;
		if (inContent && button == 0) {
			if (inside(mx, my, backRect())) {
				goBack();
				return true;
			}
			if (inside(mx, my, fwdRect())) {
				goForward();
				return true;
			}
			if (inside(mx, my, closeRect())) {
				this.onClose();
				return true;
			}
			if (this.section == Section.MODULES) {
				if (inside(mx, my, sortRect())) {
					this.sortMode = SortMode.values()[(this.sortMode.ordinal() + 1) % SortMode.values().length];
					return true;
				}
				if (inside(mx, my, filterRect())) {
					this.focus = FocusBox.HEADER;
					return true;
				}
			}
		}

		// Tabs.
		if (this.section == Section.MODULES && my >= TAB_Y - 8.0f && my <= TAB_Y + 34.0f) {
			for (TabRect tabRect : tabRects()) {
				if (inside(mx, my, tabRect.x(), TAB_Y - 8.0f, tabRect.w(), 42.0f)) {
					if (this.tab != tabRect.tab()) {
						this.tab = tabRect.tab();
						resetScroll();
					}
					return true;
				}
			}
		}

		// Content bodies.
		if (this.section == Section.MODULES) {
			if (this.tab == Tab.THEME) {
				return handleThemeClick(mx, my, button);
			}
			return handleModuleGridClick(mx, my, button);
		}
		if (this.section == Section.KEYBINDS) {
			return handleKeybindsClick(mx, my, button);
		}
		if (this.section == Section.GENERAL && button == 0 && inside(mx, my, fontChipRect())) {
			NanoUi.toggleMonocraft();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	private boolean handleModuleGridClick(double mx, double my, int button) {
		for (CardRect card : cardRects(filteredModules())) {
			if (!inside(mx, my, card.x(), card.y(), CARD_W, CARD_H)) {
				continue;
			}
			ModuleState m = card.module();
			Rect star = starRect(card);
			if (button == 0 && star.contains(mx, my)) {
				m.favorite = !m.favorite;
				return true;
			}
			Rect gear = gearRect(card);
			if (button == 1 || (button == 0 && gear.contains(mx, my))) {
				openSettings(m);
				return true;
			}
			if (button == 0) {
				toggleModule(m);
			}
			return true;
		}
		return false;
	}

	private boolean handleThemeClick(double mx, double my, int button) {
		List<ThemePalette.Palette> presets = ThemePalette.PRESETS;
		for (int i = 0; i < presets.size(); i++) {
			Rect r = presetRowRect(i);
			if (r.contains(mx, my)) {
				if (button == 0) {
					ThemePalette.apply(i);
				}
				return true;
			}
		}
		for (ModuleState m : themeTabModules()) {
			Rect r = themeModuleRowRect(m);
			if (r != null && r.contains(mx, my)) {
				if (button == 1) {
					openSettings(m);
				} else if (button == 0) {
					toggleModule(m);
				}
				return true;
			}
		}
		return false;
	}

	private boolean handleKeybindsClick(double mx, double my, int button) {
		for (ModuleState m : filteredModules()) {
			Rect r = keybindRowRect(m);
			if (r.contains(mx, my)) {
				if (button == 0) {
					this.bindingModule = m;
					this.textEdit = null;
				} else if (button == 1) {
					m.keybind = -1;
				}
				return true;
			}
		}
		return false;
	}

	private boolean handleSettingsClick(double mx, double my, int button) {
		ModuleState m = this.settingsModule;
		if (m == null) {
			return false;
		}
		if (button == 0 && inside(mx, my, panelCloseRect())) {
			closeSettings();
			return true;
		}
		if (button == 0 && inside(mx, my, masterPillRect())) {
			toggleModule(m);
			return true;
		}
		// Color picker swatches (checked before the row beneath them).
		if (this.colorPickerFor != null) {
			Rect picker = colorPickerRect(this.colorPickerFor);
			if (picker != null && picker.contains(mx, my)) {
				if (button == 0) {
					for (int i = 0; i < COLOR_PRESETS.length; i++) {
						Rect sw = colorSwatchRect(i);
						if (sw != null && sw.contains(mx, my)) {
							this.colorPickerFor.color = COLOR_PRESETS[i];
							break;
						}
					}
					this.colorPickerFor = null;
				}
				return true;
			}
		}
		for (SettingsRow row : settingsRows()) {
			if (!row.rect().contains(mx, my)) {
				continue;
			}
			SettingState s = row.state();
			switch (s.def.kind()) {
				case CHECKBOX -> {
					if (button == 0) {
						s.checked = !s.checked;
					}
				}
				case SLIDER -> {
					if (button == 0) {
						Rect track = sliderTrackRect(s);
						if (track != null && track.w() > 0) {
							s.setSliderByFraction((mx - track.x()) / track.w());
							this.draggedSlider = s;
						}
					}
				}
				case CYCLE -> {
					if (button == 1) {
						cycleSetting(s, -1);
					} else {
						cycleSetting(s, 1);
					}
				}
				case COLOR -> {
					if (button == 0) {
						this.colorPickerFor = this.colorPickerFor == s ? null : s;
					}
				}
				case KEYBIND -> {
					if (button == 0) {
						this.bindingModule = m;
					} else if (button == 1) {
						m.keybind = -1;
					}
				}
				case TEXT -> {
					if (button == 0) {
						this.textEdit = s;
						this.focus = FocusBox.NONE;
					}
				}
			}
			return true;
		}
		return true; // clicks inside the panel body are swallowed
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		Transform t = computeTransform();
		double mx = toDesignX(mouseX, t);
		double my = toDesignY(mouseY, t);

		// Over a slider row in the settings panel: nudge by one step (Aspirin behaviour).
		if (this.settingsModule != null && panelRect().contains(mx, my)) {
			for (SettingsRow row : settingsRows()) {
				if (row.state().def.kind() == ModuleCatalog.SettingKind.SLIDER && row.rect().contains(mx, my)) {
					SettingState s = row.state();
					s.setSlider(s.slider + (scrollY > 0 ? s.def.step() : -s.def.step()));
					return true;
				}
			}
			if (panelBodyRect().contains(mx, my)) {
				this.panelScrollTarget = clampPanelScroll(this.panelScrollTarget - scrollY * 42.0);
				return true;
			}
			return true;
		}

		boolean inContent = mx >= CONTENT_X && my >= GRID_Y0 && my <= GRID_BOTTOM;
		boolean scrollable = this.section == Section.MODULES || this.section == Section.KEYBINDS;
		if (inContent && scrollable) {
			this.scrollTarget = clampScroll(this.scrollTarget - scrollY * 42.0);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();

		// Keybind capture wins over everything.
		if (this.bindingModule != null) {
			this.bindingModule.keybind = key == GLFW.GLFW_KEY_ESCAPE ? -1 : key;
			this.bindingModule = null;
			return true;
		}

		// Text setting editing.
		if (this.textEdit != null) {
			if (key == GLFW.GLFW_KEY_BACKSPACE) {
				String v = this.textEdit.text;
				if (!v.isEmpty()) {
					this.textEdit.text = v.substring(0, v.length() - 1);
				}
				return true;
			}
			if (key == GLFW.GLFW_KEY_DELETE) {
				this.textEdit.text = "";
				return true;
			}
			if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_ESCAPE) {
				this.textEdit = null;
				return true;
			}
		}

		// ESC chain (Aspirin ClickGuiScreen behaviour): settings panel,
		// then search, then the GUI itself (via super -> onClose).
		if (key == GLFW.GLFW_KEY_ESCAPE) {
			if (this.settingsModule != null) {
				closeSettings();
				return true;
			}
			if (!this.query.isEmpty() || this.focus != FocusBox.NONE) {
				this.query = "";
				this.focus = FocusBox.NONE;
				return true;
			}
			return super.keyPressed(event);
		}

		if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
			FableClient.drainOpenKey();
			this.onClose();
			return true;
		}
		boolean ctrl = (event.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0;
		if (ctrl && key == GLFW.GLFW_KEY_K) {
			this.focus = FocusBox.SIDEBAR;
			return true;
		}
		if (key == GLFW.GLFW_KEY_SLASH && this.textEdit == null) {
			this.focus = FocusBox.SIDEBAR;
			return true;
		}

		if (this.focus != FocusBox.NONE) {
			if (key == GLFW.GLFW_KEY_BACKSPACE) {
				if (!this.query.isEmpty()) {
					this.query = this.query.substring(0, this.query.length() - 1);
				}
				return true;
			}
			if (key == GLFW.GLFW_KEY_DELETE) {
				this.query = "";
				return true;
			}
			if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
				this.focus = FocusBox.NONE;
				return true;
			}
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		int cp = event.codepoint();
		if (this.bindingModule != null) {
			return true;
		}
		if (this.textEdit != null) {
			if (cp >= 32 && cp != 127 && this.textEdit.text.codePointCount(0, this.textEdit.text.length()) < this.textEdit.def.textMaxLength()) {
				StringBuilder sb = new StringBuilder(this.textEdit.text);
				sb.appendCodePoint(cp);
				this.textEdit.text = sb.toString();
			}
			return true;
		}
		if (this.focus == FocusBox.NONE) {
			return super.charTyped(event);
		}
		if (cp >= 32 && cp != 127 && this.query.length() < 48) {
			StringBuilder sb = new StringBuilder(this.query);
			sb.appendCodePoint(cp);
			this.query = sb.toString();
		}
		return true;
	}

	// ------------------------------------------------------------ module actions / navigation

	private void toggleModule(ModuleState m) {
		m.enabled = !m.enabled;
		if (m.enabled) {
			this.recent.remove(m.name());
			this.recent.add(0, m.name());
		}
	}

	private void openSettings(ModuleState m) {
		this.settingsModule = m;
		this.colorPickerFor = null;
		this.textEdit = null;
		this.panelScroll = 0.0;
		this.panelScrollTarget = 0.0;
	}

	private void closeSettings() {
		this.settingsModule = null;
		this.colorPickerFor = null;
		this.textEdit = null;
		this.draggedSlider = null;
	}

	private static void cycleSetting(SettingState s, int delta) {
		int n = s.def.options() == null ? 0 : s.def.options().length;
		if (n <= 0) {
			return;
		}
		s.cycle = ((s.cycle + delta) % n + n) % n;
	}

	private void navigate(Section target) {
		if (target == this.section) {
			return;
		}
		this.backStack.push(this.section);
		this.fwdStack.clear();
		this.section = target;
		closeSettings();
		this.focus = FocusBox.NONE;
		this.textEdit = null;
		resetScroll();
	}

	private void goBack() {
		if (this.backStack.isEmpty()) {
			return;
		}
		this.fwdStack.push(this.section);
		this.section = this.backStack.pop();
		closeSettings();
		resetScroll();
	}

	private void goForward() {
		if (this.fwdStack.isEmpty()) {
			return;
		}
		this.backStack.push(this.section);
		this.section = this.fwdStack.pop();
		closeSettings();
		resetScroll();
	}

	private void resetScroll() {
		this.scroll = 0.0;
		this.scrollTarget = 0.0;
	}

	private List<ModuleState> filteredModules() {
		String q = this.query.trim().toLowerCase(Locale.ROOT);
		List<ModuleState> out = new ArrayList<>();
		for (ModuleState m : this.modules) {
			if (this.section == Section.KEYBINDS) {
				// handled below (all modules)
			} else if (this.section == Section.MODULES) {
				if (this.tab == Tab.THEME) {
					continue;
				} else if (this.tab == Tab.FAVORITES) {
					if (!m.favorite) continue;
				} else if (this.tab.category != null && m.def.category() != this.tab.category) {
					continue;
				}
			} else {
				continue;
			}
			if (!q.isEmpty()
				&& !m.name().toLowerCase(Locale.ROOT).contains(q)
				&& !m.def.category().title.toLowerCase(Locale.ROOT).contains(q)) {
				continue;
			}
			out.add(m);
		}
		if (this.section == Section.MODULES) {
			switch (this.sortMode) {
				case NAME -> out.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
				case RECENT -> out.sort((a, b) -> {
					int ia = this.recent.indexOf(a.name());
					int ib = this.recent.indexOf(b.name());
					if (ia < 0) ia = Integer.MAX_VALUE;
					if (ib < 0) ib = Integer.MAX_VALUE;
					return Integer.compare(ia, ib);
				});
				case RECOMMENDED -> {
					// catalog order preserved
				}
			}
		} else if (this.section == Section.KEYBINDS) {
			out.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
		}
		return out;
	}

	private List<ModuleState> themeTabModules() {
		List<ModuleState> out = new ArrayList<>();
		String q = this.query.trim().toLowerCase(Locale.ROOT);
		for (ModuleState m : this.modules) {
			if (m.def.category() != ModuleCatalog.Category.THEME) {
				continue;
			}
			if (!q.isEmpty() && !m.name().toLowerCase(Locale.ROOT).contains(q)) {
				continue;
			}
			out.add(m);
		}
		return out;
	}

	private int tabCount(Tab t) {
		int n = 0;
		for (ModuleState m : this.modules) {
			boolean match = switch (t) {
				case ALL -> true;
				case FAVORITES -> m.favorite;
				case ESP, VISUAL, WORLD, RENDER, HUD, THEME -> m.def.category() == t.category;
			};
			if (match) {
				n++;
			}
		}
		return n;
	}

	private boolean tabAnyEnabled(Tab t) {
		for (ModuleState m : this.modules) {
			boolean match = switch (t) {
				case ALL -> true;
				case FAVORITES -> m.favorite;
				case ESP, VISUAL, WORLD, RENDER, HUD, THEME -> m.def.category() == t.category;
			};
			if (match && m.enabled) {
				return true;
			}
		}
		return false;
	}

	private float contentHeight() {
		if (this.section == Section.KEYBINDS) {
			List<ModuleState> entries = filteredModules();
			return entries.isEmpty() ? 0.0f : 4.0f + entries.size() * 52.0f;
		}
		if (this.section != Section.MODULES) {
			return 0.0f;
		}
		if (this.tab == Tab.THEME) {
			float h = ThemePalette.PRESETS.size() * 52.0f;
			List<ModuleState> tm = themeTabModules();
			if (!tm.isEmpty()) {
				h += 44.0f + tm.size() * 52.0f;
			}
			return h + 8.0f;
		}
		List<ModuleState> entries = filteredModules();
		if (entries.isEmpty()) {
			return 0.0f;
		}
		int rows = (entries.size() + 3) / 4;
		return 4.0f + rows * (CARD_H + CARD_GAP);
	}

	private float clampScroll(double v) {
		float h = contentHeight();
		float viewport = GRID_BOTTOM - GRID_Y0;
		float max = Math.max(0.0f, h - viewport);
		return (float) Math.max(0.0, Math.min(v, max));
	}

	private float panelContentHeight() {
		if (this.settingsModule == null) {
			return 0.0f;
		}
		return settingsContentHeight(this.settingsModule);
	}

	private float settingsContentHeight(ModuleState m) {
		float h = 4.0f;
		int idx = 0;
		for (SettingState s : m.settings) {
			if (idx > 0 && idx % 5 == 0) {
				h += SETTINGS_DIVIDER_GAP;
			}
			idx++;
			h += SETTINGS_ROW_H;
			if (s.def.kind() == ModuleCatalog.SettingKind.COLOR && this.colorPickerFor == s) {
				h += colorPickerHeight();
			}
		}
		return h;
	}

	private float clampPanelScroll(double v) {
		Rect body = panelBodyRect();
		float max = Math.max(0.0f, panelContentHeight() - body.h());
		return (float) Math.max(0.0, Math.min(v, max));
	}

	private record SettingsRow(SettingState state, Rect rect) {
	}

	private List<SettingsRow> settingsRows() {
		List<SettingsRow> out = new ArrayList<>();
		if (this.settingsModule == null) {
			return out;
		}
		Rect body = panelBodyRect();
		float x = PANEL_X + PANEL_PAD_X;
		float w = PANEL_W - PANEL_PAD_X * 2.0f;
		float rowY = body.y() + 4.0f - (float) this.panelScroll;
		int idx = 0;
		for (SettingState s : this.settingsModule.settings) {
			if (idx > 0 && idx % 5 == 0) {
				rowY += SETTINGS_DIVIDER_GAP;
			}
			idx++;
			out.add(new SettingsRow(s, new Rect(x, rowY, w, SETTINGS_ROW_H)));
			rowY += SETTINGS_ROW_H;
			if (s.def.kind() == ModuleCatalog.SettingKind.COLOR && this.colorPickerFor == s) {
				rowY += colorPickerHeight();
			}
		}
		return out;
	}

	private float colorPickerHeight() {
		int rows = (COLOR_PRESETS.length + 3) / 4;
		return rows * 38.0f + 16.0f + 4.0f;
	}

	private Rect colorPickerRect(SettingState forSetting) {
		for (SettingsRow row : settingsRows()) {
			if (row.state() == forSetting) {
				float x = row.rect().x() - 4.0f;
				float y = row.rect().y() + SETTINGS_ROW_H + 4.0f;
				float w = row.rect().w() + 8.0f;
				int rows = (COLOR_PRESETS.length + 3) / 4;
				return new Rect(x, y, w, rows * 38.0f + 16.0f);
			}
		}
		return null;
	}

	private Rect colorSwatchRect(int presetIndex) {
		if (this.colorPickerFor == null) {
			return null;
		}
		Rect picker = colorPickerRect(this.colorPickerFor);
		if (picker == null) {
			return null;
		}
		int col = presetIndex % 4;
		int row = presetIndex / 4;
		float sx = picker.x() + 12.0f + col * 38.0f;
		float sy = picker.y() + 8.0f + row * 38.0f;
		return new Rect(sx, sy, 28.0f, 28.0f);
	}

	private Rect sliderTrackRect(SettingState s) {
		Rect rowsX = rowInnerRect(s);
		if (rowsX == null) {
			return null;
		}
		float x1 = rowsX.x() + 118.0f;
		float x2 = rowsX.x() + rowsX.w() - 118.0f;
		float cy = rowsX.y() + SETTINGS_ROW_H - 10.0f;
		return new Rect(x1, cy - 3.0f, Math.max(0.0f, x2 - x1), 6.0f);
	}

	private Rect rowInnerRect(SettingState s) {
		for (SettingsRow row : settingsRows()) {
			if (row.state() == s) {
				return row.rect();
			}
		}
		return null;
	}

	// ------------------------------------------------------------ layout rects (design space)

	private Rect sidebarSearchRect() {
		return new Rect(16.0f, 100.0f, SIDEBAR_W - 32.0f, 46.0f);
	}

	private Rect navRect(Section s) {
		int ord = s.ordinal();
		float y = ord < 5 ? 196.0f + ord * 52.0f : 492.0f + (ord - 5) * 52.0f;
		return new Rect(14.0f, y, SIDEBAR_W - 28.0f, 46.0f);
	}

	private Rect backRect() {
		return new Rect(CONTENT_X, 28.0f, 36.0f, 36.0f);
	}

	private Rect fwdRect() {
		return new Rect(CONTENT_X + 44.0f, 28.0f, 36.0f, 36.0f);
	}

	private Rect closeRect() {
		return new Rect(CONTENT_RIGHT - 44.0f, 26.0f, 40.0f, 40.0f);
	}

	private Rect sortRect() {
		return new Rect(CONTENT_RIGHT - 252.0f, 28.0f, 196.0f, 40.0f);
	}

	private Rect filterRect() {
		return new Rect(CONTENT_RIGHT - 624.0f, 28.0f, 360.0f, 40.0f);
	}

	private List<TabRect> tabRects() {
		List<TabRect> out = new ArrayList<>();
		float x = CONTENT_X;
		for (Tab t : Tab.values()) {
			out.add(new TabRect(t, x, t.width));
			x += t.width + 26.0f;
		}
		return out;
	}

	private List<CardRect> cardRects(List<ModuleState> entries) {
		List<CardRect> out = new ArrayList<>();
		for (int i = 0; i < entries.size(); i++) {
			int col = i % 4;
			int row = i / 4;
			float x = CONTENT_X + col * (CARD_W + CARD_GAP);
			float y = GRID_Y0 + 4.0f + row * (CARD_H + CARD_GAP) - (float) this.scroll;
			out.add(new CardRect(entries.get(i), x, y));
		}
		return out;
	}

	private Rect pillRect(CardRect card) {
		return new Rect(card.x() + CARD_W - 16.0f - 52.0f, card.y() + 16.0f, 52.0f, 26.0f);
	}

	private Rect starRect(CardRect card) {
		return new Rect(card.x() + 6.0f, card.y() + CARD_H - 40.0f, 34.0f, 34.0f);
	}

	private Rect gearRect(CardRect card) {
		return new Rect(card.x() + CARD_W - 42.0f, card.y() + CARD_H - 40.0f, 34.0f, 34.0f);
	}

	private Rect presetRowRect(int index) {
		return new Rect(CONTENT_X, GRID_Y0 + 30.0f + index * 52.0f - (float) this.scroll, CONTENT_W, 46.0f);
	}

	private Rect themeModuleRowRect(ModuleState m) {
		int idx = themeTabModules().indexOf(m);
		if (idx < 0) {
			return null;
		}
		float y = GRID_Y0 + 30.0f + ThemePalette.PRESETS.size() * 52.0f + 40.0f + idx * 52.0f - (float) this.scroll;
		return new Rect(CONTENT_X, y, CONTENT_W, 46.0f);
	}

	private Rect keybindRowRect(ModuleState m) {
		int idx = filteredModules().indexOf(m);
		float y = GRID_Y0 + 4.0f + Math.max(0, idx) * 52.0f - (float) this.scroll;
		return new Rect(CONTENT_X, y, CONTENT_W, 46.0f);
	}

	private Rect panelRect() {
		return new Rect(PANEL_X, PANEL_Y, PANEL_W, DH - PANEL_Y * 2.0f);
	}

	private Rect panelCloseRect() {
		return new Rect(PANEL_X + PANEL_W - 50.0f, PANEL_Y + 9.0f, 36.0f, 36.0f);
	}

	private Rect masterPillRect() {
		return new Rect(PANEL_X + PANEL_W - 16.0f - 60.0f,
			PANEL_Y + PANEL_HEADER_H + (PANEL_SUB_H - 32.0f) / 2.0f, 60.0f, 32.0f);
	}

	private Rect panelBodyRect() {
		float y = PANEL_Y + PANEL_HEADER_H + PANEL_SUB_H;
		return new Rect(PANEL_X, y, PANEL_W, DH - PANEL_Y * 2.0f - PANEL_HEADER_H - PANEL_SUB_H);
	}

	// ------------------------------------------------------------ NanoVG drawing

	public void drawNano() {
		Transform t = computeTransform();
		NanoUi ui = NanoUi.get();
		if (!ui.beginFrame(t.logicalW(), t.logicalH(), t.pixelRatio(), t.fbW(), t.fbH())) {
			return;
		}
		try {
			ui.rect(0.0f, 0.0f, t.logicalW(), t.logicalH(), DIM_BG);
			ui.save();
			ui.translate(t.offX(), t.offY());
			ui.scale(t.scale(), t.scale());
			ThemePalette.Palette P = pal();

			ui.roundedRect(10.0f, 14.0f, DW, DH, RADIUS, 0x52000000);
			ui.roundedRect(0.0f, 0.0f, DW, DH, RADIUS, P.panel());
			ui.roundedRectOutline(0.0f, 0.0f, DW, DH, RADIUS, 2.0f, P.line());

			ui.save();
			ui.scissor(0.0f, 0.0f, SIDEBAR_W + 2.0f, DH);
			ui.roundedRect(0.0f, 0.0f, SIDEBAR_W + RADIUS, DH, RADIUS, P.bg());
			drawSidebar(ui, P);
			ui.restore();
			ui.line(SIDEBAR_W, 16.0f, SIDEBAR_W, DH - 16.0f, 1.5f, withAlpha(P.line(), 0.5));

			drawContent(ui, P);
			drawSettingsPanel(ui, P);
			ui.restore();
		} finally {
			ui.endFrame();
		}
	}

	private void drawContent(NanoUi ui, ThemePalette.Palette P) {
		drawHeader(ui, P);
		switch (this.section) {
			case MODULES -> {
				drawTabs(ui, P);
				if (this.tab == Tab.THEME) {
					drawThemeTab(ui, P);
				} else {
					drawModulesGrid(ui, P);
				}
			}
			case KEYBINDS -> drawKeybindsPage(ui, P);
			case GENERAL -> drawGeneralPage(ui, P);
			case PROFILES -> drawPlaceholderPage(ui, P, "Profiles",
				"Save and load module setups per server,", "with exportable config codes.", "", "Coming soon.");
			case FRIENDS -> drawPlaceholderPage(ui, P, "Friends",
				"Friends are highlighted by ESP and trackers", "and can get their own color.", "", "Coming soon.");
			case WAYPOINTS -> drawPlaceholderPage(ui, P, "Waypoints",
				"Saved locations with labels and colors,", "synced to the server you are on.", "", "Coming soon.");
			case EDIT_HUD -> drawPlaceholderPage(ui, P, "Edit HUD",
				"Drag HUD elements to rearrange your overlay.", "", "", "Coming soon.");
		}
	}

	private void drawEmblem(NanoUi ui, float cx, float cy, float r, int ring) {
		ui.circle(cx, cy, r, withAlpha(0xFFE9E4D8, 0.16));
		ui.circleOutline(cx, cy, r, 2.2f, ring);
		float ir = Math.max(3.0f, r - Math.max(4.0f, r / 4.0f));
		ui.circleOutline(cx, cy, ir, 1.8f, withAlpha(ring, 0.55));
		float half = Math.max(4.0f, r * 0.72f);
		ui.line(cx - half, cy, cx + half, cy, 2.2f, withAlpha(ring, 0.9));
		ui.line(cx - r + r / 3.0f, cy - r + 3.0f, cx - r / 3.0f, cy - r + 4.5f, 2.0f, withAlpha(0xFFFFFFFF, 0.5));
	}

	private void drawSidebar(NanoUi ui, ThemePalette.Palette P) {
		drawEmblem(ui, 44.0f, 46.0f, 17.0f, P.cream());
		ui.textMid(NanoUi.monoBoldFont(), 27.0f, 72.0f, 46.0f, "FABLE", P.cream(), NanoUi.ALIGN_LEFT);
		float wordW = ui.textWidth(NanoUi.monoBoldFont(), 27.0f, "FABLE");
		ui.textMid(NanoUi.monoFont(), 27.0f, 72.0f + wordW + 10.0f, 46.0f, "CLIENT", P.muted(), NanoUi.ALIGN_LEFT);
		ui.textLeft(NanoUi.monoFont(), 15.0f, 24.0f, 80.0f, "Just what the doctor ordered.", P.creamDim());

		// Search box (Aspirin style: "/" prefix in cream-dim).
		Rect sr = sidebarSearchRect();
		boolean searchFocused = this.focus == FocusBox.SIDEBAR;
		ui.roundedRect(sr.x(), sr.y(), sr.w(), sr.h(), 10.0f, P.panelHover());
		ui.roundedRectOutline(sr.x(), sr.y(), sr.w(), sr.h(), 10.0f, 1.5f, searchFocused ? P.creamDim() : P.line());
		ui.textMid(NanoUi.monoFont(), 20.0f, sr.x() + 20.0f, sr.y() + sr.h() / 2.0f, "/", P.creamDim(), NanoUi.ALIGN_CENTER);
		ui.save();
		ui.scissor(sr.x() + 36.0f, sr.y(), sr.w() - 46.0f, sr.h());
		String shown = this.query.isEmpty() ? "Search" : this.query;
		int shownColor = this.query.isEmpty() && !searchFocused ? P.muted() : P.text();
		ui.textMid(NanoUi.monoFont(), 20.0f, sr.x() + 36.0f, sr.y() + sr.h() / 2.0f, shown, shownColor, NanoUi.ALIGN_LEFT);
		ui.restore();

		ui.textLeft(NanoUi.monoFont(), 14.0f, 24.0f, navRect(Section.MODULES).y() - 28.0f, "MODS & OPTIONS", P.dim());
		ui.textLeft(NanoUi.monoFont(), 14.0f, 24.0f, navRect(Section.GENERAL).y() - 28.0f, "CLIENT", P.dim());

		for (Section s : Section.values()) {
			Rect r = navRect(s);
			boolean active = this.section == s;
			boolean hover = r.contains(this.mouseX, this.mouseY);
			if (active) {
				ui.roundedRect(r.x(), r.y(), r.w(), r.h(), 10.0f, P.panelHover());
			} else if (hover) {
				ui.roundedRect(r.x(), r.y(), r.w(), r.h(), 10.0f, withAlpha(P.cream(), 0.08));
			}
			int color = active ? P.text() : P.muted();
			drawSectionIcon(ui, s, r.x() + 24.0f, r.y() + r.h() / 2.0f, color);
			ui.textMid(NanoUi.monoFont(), 21.0f, r.x() + 48.0f, r.y() + r.h() / 2.0f, s.title, color, NanoUi.ALIGN_LEFT);
		}

		Rect uc = new Rect(14.0f, DH - 140.0f, SIDEBAR_W - 28.0f, 64.0f);
		ui.roundedRect(uc.x(), uc.y(), uc.w(), uc.h(), 12.0f, P.panelHover());
		ui.roundedRectOutline(uc.x(), uc.y(), uc.w(), uc.h(), 12.0f, 1.5f, P.line());
		float avatarCx = uc.x() + 36.0f;
		float avatarCy = uc.y() + uc.h() / 2.0f;
		ui.circleOutline(avatarCx, avatarCy, 17.0f, 2.0f, P.creamDim());
		ui.textMid(NanoUi.monoBoldFont(), 20.0f, avatarCx, avatarCy, "P", P.creamDim(), NanoUi.ALIGN_CENTER);
		ui.textLeft(NanoUi.monoFont(), 20.0f, uc.x() + 66.0f, uc.y() + 12.0f, "Player", P.text());
		ui.textLeft(NanoUi.monoFont(), 15.0f, uc.x() + 66.0f, uc.y() + 38.0f, "Fabric - 1.21.11", P.muted());

		ui.textLeft(NanoUi.monoFont(), 14.0f, 22.0f, DH - 62.0f, "Right Shift to close", P.dim());
		ui.textLeft(NanoUi.monoFont(), 14.0f, 22.0f, DH - 38.0f, "Fable 0.4.0", P.dim());
	}

	private void drawSectionIcon(NanoUi ui, Section s, float cx, float cy, int color) {
		switch (s) {
			case MODULES -> {
				float o = 7.0f;
				float sz = 9.0f;
				ui.roundedRect(cx - o - sz / 2.0f, cy - o - sz / 2.0f, sz, sz, 2.5f, color);
				ui.roundedRect(cx + o - sz / 2.0f, cy - o - sz / 2.0f, sz, sz, 2.5f, color);
				ui.roundedRect(cx - o - sz / 2.0f, cy + o - sz / 2.0f, sz, sz, 2.5f, color);
				ui.roundedRect(cx + o - sz / 2.0f, cy + o - sz / 2.0f, sz, sz, 2.5f, color);
			}
			case PROFILES -> {
				ui.circleOutline(cx, cy - 5.0f, 6.0f, 2.0f, color);
				ui.arc(cx, cy + 11.0f, 11.0f, (float) (Math.PI * 1.08), (float) (Math.PI * 1.92), 2.0f, color);
			}
			case FRIENDS -> {
				ui.circleOutline(cx - 6.0f, cy - 3.0f, 7.0f, 2.0f, color);
				ui.circleOutline(cx + 7.0f, cy - 3.0f, 7.0f, 2.0f, color);
				ui.line(cx - 6.0f, cy + 5.0f, cx + 7.0f, cy + 5.0f, 2.0f, color);
			}
			case KEYBINDS -> {
				ui.circleOutline(cx - 6.0f, cy - 1.0f, 6.0f, 2.0f, color);
				ui.line(cx - 2.0f, cy + 3.0f, cx + 10.0f, cy + 10.0f, 2.0f, color);
				ui.line(cx + 5.0f, cy + 6.0f, cx + 10.0f, cy + 4.0f, 2.0f, color);
			}
			case WAYPOINTS -> {
				ui.circleOutline(cx, cy - 4.0f, 7.0f, 2.0f, color);
				ui.polyline(new float[]{cx - 6.0f, cy + 1.0f, cx + 6.0f, cy + 1.0f, cx, cy + 11.0f}, true, 2.0f, color);
			}
			case GENERAL -> drawGearIcon(ui, cx, cy, 11.0f, color, 2.0f);
			case EDIT_HUD -> {
				float[] ys = {cy - 9.0f, cy, cy + 9.0f};
				float[] knobX = {cx + 3.0f, cx - 5.0f, cx + 6.0f};
				for (int i = 0; i < 3; i++) {
					ui.line(cx - 11.0f, ys[i], cx + 11.0f, ys[i], 2.0f, color);
					ui.circle(knobX[i], ys[i], 3.5f, color);
				}
			}
		}
	}

	private void drawGearIcon(NanoUi ui, float cx, float cy, float r, int color, float strokeW) {
		ui.circleOutline(cx, cy, r * 0.42f, strokeW, color);
		for (int i = 0; i < 6; i++) {
			double a = i * Math.PI / 3.0;
			ui.line(cx + (float) Math.cos(a) * r * 0.55f, cy + (float) Math.sin(a) * r * 0.55f,
				cx + (float) Math.cos(a) * r * 0.95f, cy + (float) Math.sin(a) * r * 0.95f, strokeW, color);
		}
		ui.circle(cx, cy, r * 0.14f, color);
	}

	private void drawChevron(NanoUi ui, float cx, float cy, float size, boolean left, int color, float strokeW) {
		float dir = left ? 1.0f : -1.0f;
		ui.polyline(new float[]{
			cx + dir * size * 0.4f, cy - size * 0.7f,
			cx - dir * size * 0.4f, cy,
			cx + dir * size * 0.4f, cy + size * 0.7f
		}, false, strokeW, color);
	}

	private void drawHeader(NanoUi ui, ThemePalette.Palette P) {
		float cy = HEADER_Y + HEADER_H / 2.0f;
		Rect back = backRect();
		Rect fwd = fwdRect();
		drawChevron(ui, back.x() + back.w() / 2.0f, cy, 20.0f, true,
			this.backStack.isEmpty() ? P.dim() : (back.contains(this.mouseX, this.mouseY) ? P.text() : P.muted()), 2.2f);
		drawChevron(ui, fwd.x() + fwd.w() / 2.0f, cy, 20.0f, false,
			this.fwdStack.isEmpty() ? P.dim() : (fwd.contains(this.mouseX, this.mouseY) ? P.text() : P.muted()), 2.2f);

		float titleX = CONTENT_X + 96.0f;
		float titleMax = (this.section == Section.MODULES ? filterRect().x() - 18.0f : closeRect().x() - 18.0f) - titleX;
		String title = ellipsizeUi(ui, NanoUi.monoBoldFont(), 29.0f, this.section.title, Math.max(40.0f, titleMax));
		ui.textMid(NanoUi.monoBoldFont(), 29.0f, titleX, cy, title, P.text(), NanoUi.ALIGN_LEFT);

		if (this.section == Section.MODULES) {
			Rect fr = filterRect();
			boolean filterFocused = this.focus == FocusBox.HEADER;
			ui.roundedRect(fr.x(), fr.y(), fr.w(), fr.h(), 10.0f, P.panelHover());
			ui.roundedRectOutline(fr.x(), fr.y(), fr.w(), fr.h(), 10.0f, 1.5f, filterFocused ? P.creamDim() : P.line());
			ui.save();
			ui.scissor(fr.x() + 16.0f, fr.y(), fr.w() - 32.0f, fr.h());
			String shown = this.query.isEmpty() ? "Filter mods" : this.query;
			int shownColor = this.query.isEmpty() && !filterFocused ? P.muted() : P.text();
			ui.textMid(NanoUi.monoFont(), 19.0f, fr.x() + 16.0f, cy, shown, shownColor, NanoUi.ALIGN_LEFT);
			ui.restore();

			Rect sr = sortRect();
			ui.roundedRect(sr.x(), sr.y(), sr.w(), sr.h(), 10.0f, P.panelHover());
			ui.roundedRectOutline(sr.x(), sr.y(), sr.w(), sr.h(), 10.0f, 1.5f, P.line());
			ui.textMid(NanoUi.monoFont(), 19.0f, sr.x() + 16.0f, cy, this.sortMode.label, P.text(), NanoUi.ALIGN_LEFT);
			drawChevron(ui, sr.x() + sr.w() - 20.0f, cy - 5.0f, 11.0f, true, P.muted(), 1.8f);
			// rotate previous chevron to up/down pair
			ui.line(sr.x() + sr.w() - 26.0f, cy - 4.0f, sr.x() + sr.w() - 20.0f, cy - 9.0f, 1.8f, P.muted());
			ui.line(sr.x() + sr.w() - 14.0f, cy - 4.0f, sr.x() + sr.w() - 20.0f, cy - 9.0f, 1.8f, P.muted());
			ui.line(sr.x() + sr.w() - 26.0f, cy + 8.0f, sr.x() + sr.w() - 20.0f, cy + 3.0f, 1.8f, P.muted());
			ui.line(sr.x() + sr.w() - 14.0f, cy + 8.0f, sr.x() + sr.w() - 20.0f, cy + 3.0f, 1.8f, P.muted());
		}

		Rect cr = closeRect();
		int closeColor = cr.contains(this.mouseX, this.mouseY) ? P.text() : P.muted();
		float ccx = cr.x() + cr.w() / 2.0f;
		float ccy = cr.y() + cr.h() / 2.0f;
		ui.line(ccx - 8.0f, ccy - 8.0f, ccx + 8.0f, ccy + 8.0f, 2.4f, closeColor);
		ui.line(ccx + 8.0f, ccy - 8.0f, ccx - 8.0f, ccy + 8.0f, 2.4f, closeColor);
	}

	private void drawTabs(NanoUi ui, ThemePalette.Palette P) {
		for (TabRect tr : tabRects()) {
			boolean active = this.tab == tr.tab();
			int color = active ? P.text() : P.muted();
			ui.textMid(NanoUi.monoFont(), 21.0f, tr.x(), TAB_Y + 14.0f, tr.tab().title, color, NanoUi.ALIGN_LEFT);
			float nameW = ui.textWidth(NanoUi.monoFont(), 21.0f, tr.tab().title);
			int countColor = tabAnyEnabled(tr.tab()) ? P.creamDim() : P.dim();
			ui.textMid(NanoUi.monoFont(), 17.0f, tr.x() + nameW + 8.0f, TAB_Y + 15.0f,
				String.valueOf(tabCount(tr.tab())), countColor, NanoUi.ALIGN_LEFT);
			if (active) {
				ui.roundedRect(tr.x(), TAB_Y + 28.0f, tr.w(), 3.0f, 1.5f, P.cream());
			}
		}
	}
	private void drawModulesGrid(NanoUi ui, ThemePalette.Palette P) {
		List<ModuleState> entries = filteredModules();
		ui.save();
		ui.scissor(CONTENT_X - 4.0f, GRID_Y0 - 8.0f, CONTENT_W + 8.0f, GRID_BOTTOM - GRID_Y0 + 12.0f);
		if (entries.isEmpty()) {
			String msg = this.query.isEmpty()
				? (this.tab == Tab.FAVORITES ? "No favorites yet. Star a mod to pin it here." : "No modules in this category.")
				: "No modules match \"" + this.query + "\"";
			ui.textMid(NanoUi.monoFont(), 19.0f, CONTENT_X + CONTENT_W / 2.0f, GRID_Y0 + 44.0f, msg, P.muted(), NanoUi.ALIGN_CENTER);
		} else {
			for (CardRect card : cardRects(entries)) {
				drawModuleCard(ui, P, card);
			}
		}
		ui.restore();
		drawGridScrollbar(ui, P);
	}

	private void drawGridScrollbar(NanoUi ui, ThemePalette.Palette P) {
		float h = contentHeight();
		float viewport = GRID_BOTTOM - GRID_Y0;
		if (h <= viewport) {
			return;
		}
		float trackX = CONTENT_RIGHT + 4.0f;
		float trackY = GRID_Y0;
		float trackH = viewport;
		float thumbH = Math.max(28.0f, trackH * viewport / h);
		double maxScroll = Math.max(1.0, h - viewport);
		float thumbY = trackY + (float) (trackH - thumbH) * (float) (this.scroll / maxScroll);
		ui.roundedRect(trackX, thumbY, 4.0f, thumbH, 2.0f, withAlpha(P.cream(), 0.75));
	}

	private void drawModuleCard(NanoUi ui, ThemePalette.Palette P, CardRect card) {
		ModuleState m = card.module();
		float x = card.x();
		float y = card.y();
		double hover = m.hoverAnim;

		// Aspirin glow on hover/enabled cards (renderNvg glow spread).
		if (hover > 0.02 || m.toggleAnim > 0.02) {
			double a = Math.max(hover, m.toggleAnim) * 0.15;
			ui.roundedRect(x - 4.0f, y - 4.0f, CARD_W + 8.0f, CARD_H + 8.0f, RADIUS + 2.0f, withAlpha(P.cream(), a * 0.5));
		}
		int fill = ThemePalette.lerpColor(P.panelHover(), P.panel(), hover);
		ui.roundedRect(x, y, CARD_W, CARD_H, RADIUS, fill);
		ui.roundedRectOutline(x, y, CARD_W, CARD_H, RADIUS, 1.5f, P.line());

		// Icon tile.
		float tileX = x + 16.0f;
		float tileY = y + 16.0f;
		float tileSize = 46.0f;
		ui.roundedRect(tileX, tileY, tileSize, tileSize, 10.0f,
			m.enabled ? P.cream() : withAlpha(P.creamDim(), 0.85));
		drawCategoryGlyph(ui, m.def.category(), tileX + tileSize / 2.0f, tileY + tileSize / 2.0f,
			m.enabled ? P.bg() : P.bg(), 11.0f);

		// Name (ellipsized to the space before the pill).
		Rect pill = pillRect(card);
		float nameMaxW = pill.x() - (tileX + tileSize + 14.0f) - 10.0f;
		String name = ellipsizeUi(ui, NanoUi.monoBoldFont(), 21.0f, m.name(), Math.max(40.0f, nameMaxW));
		ui.textLeft(NanoUi.monoBoldFont(), 21.0f, tileX + tileSize + 14.0f, y + 21.0f, name, P.text());

		// Description (two lines, mono 15.5).
		float descX = x + 18.0f;
		float descW = CARD_W - 36.0f;
		List<String> lines = wrapTextUi(ui, NanoUi.monoFont(), 15.5f, m.def.desc(), descW);
		float descY = y + 78.0f;
		for (int i = 0; i < Math.min(2, lines.size()); i++) {
			ui.textLeft(NanoUi.monoFont(), 15.5f, descX, descY + i * 19.0f, lines.get(i), P.muted());
		}

		// Footer: star + keybind chip.
		Rect star = starRect(card);
		float scx = star.x() + star.w() / 2.0f;
		float scy = star.y() + star.h() / 2.0f;
		drawStar(ui, scx, scy, 11.0f, m.favorite ? P.cream() : P.dim(), m.favorite);
		String keyLabel = m.keybind >= 0 ? KeyNames.getKeyName(m.keybind) : "Unbound";
		float keyW = ui.textWidth(NanoUi.monoFont(), 15.0f, keyLabel) + 20.0f;
		float keyX = star.x() + star.w() + 6.0f;
		float keyY = star.y() + 3.0f;
		ui.roundedRect(keyX, keyY, keyW, 28.0f, 8.0f, P.panel());
		ui.roundedRectOutline(keyX, keyY, keyW, 28.0f, 8.0f, 1.0f, P.line());
		ui.textMid(NanoUi.monoFont(), 15.0f, keyX + keyW / 2.0f, keyY + 15.0f, keyLabel, P.muted(), NanoUi.ALIGN_CENTER);

		// Gear + pill.
		Rect gear = gearRect(card);
		drawGearIcon(ui, gear.x() + gear.w() / 2.0f, gear.y() + gear.h() / 2.0f, 12.0f,
			gear.contains(this.mouseX, this.mouseY) ? P.text() : P.muted(), 2.0f);
		drawAspirinPill(ui, pill, m.toggleAnim, P);
	}

	/** AspirinPanel pill: 28x14 at UI scale, knob 8, inset 3; off PILL_TRACK_OFF, on CREAM. */
	private void drawAspirinPill(NanoUi ui, Rect rect, double anim, ThemePalette.Palette P) {
		float w = rect.w();
		float h = rect.h();
		float knob = h - 6.0f;
		float kx = rect.x() + 3.0f + (w - h) * (float) anim;
		int track = ThemePalette.lerpColor(PILL_TRACK_OFF, P.cream(), anim);
		ui.roundedRect(rect.x(), rect.y(), w, h, h / 2.0f, track);
		ui.circle(kx + knob / 2.0f, rect.y() + h / 2.0f, knob / 2.0f, P.text());
	}

	private void drawStar(NanoUi ui, float cx, float cy, float r, int color, boolean filled) {
		float[] pts = new float[10];
		for (int i = 0; i < 10; i++) {
			double a = -Math.PI / 2.0 + i * Math.PI / 5.0;
			float rr = (i % 2 == 0) ? r : r * 0.45f;
			pts[i * 2] = cx + (float) Math.cos(a) * rr;
			pts[i * 2 + 1] = cy + (float) Math.sin(a) * rr;
		}
		if (filled) {
			ui.polygon(pts, color);
		} else {
			ui.polyline(pts, true, 1.8f, color);
		}
	}

	private void drawCategoryGlyph(NanoUi ui, ModuleCatalog.Category category, float cx, float cy, int color, float size) {
		switch (category) {
			case ESP -> {
				float half = size * 0.55f;
				float[][] corners = {{cx - half, cy - half}, {cx + half, cy - half}, {cx - half, cy + half}, {cx + half, cy + half}};
				for (float[] c : corners) {
					float sx = c[0] < cx ? 1.0f : -1.0f;
					float sy = c[1] < cy ? 1.0f : -1.0f;
					ui.polyline(new float[]{
						c[0] + sx * size * 0.45f, c[1],
						c[0], c[1],
						c[0], c[1] + sy * size * 0.45f
					}, false, 2.2f, color);
				}
			}
			case VISUAL -> {
				ui.circle(cx, cy, size * 0.45f, color);
				float ir = size * 0.7f;
				ui.circleOutline(cx, cy, ir, 1.6f, withAlpha(color, 0.55));
			}
			case WORLD -> {
				float[] pts = {cx - size * 0.6f, cy + size * 0.35f, cx, cy - size * 0.55f, cx + size * 0.6f, cy + size * 0.35f, cx, cy + size * 0.05f};
				ui.polyline(pts, true, 2.0f, color);
			}
			case RENDER -> {
				ui.roundedRect(cx - size * 0.55f, cy - size * 0.55f, size * 1.1f, size * 1.1f, 3.0f, color);
				ui.circle(cx, cy, size * 0.22f, withAlpha(0xFFFFFFFF, 0.85));
			}
			case HUD -> {
				ui.roundedRectOutline(cx - size * 0.6f, cy - size * 0.45f, size * 1.2f, size * 0.9f, 3.0f, 2.0f, color);
				ui.line(cx - size * 0.6f, cy - size * 0.1f, cx + size * 0.6f, cy - size * 0.1f, 2.0f, color);
				ui.line(cx - size * 0.35f, cy - size * 0.45f, cx - size * 0.35f, cy + size * 0.45f, 2.0f, color);
			}
			case THEME -> {
				ui.circle(cx, cy, size * 0.5f, color);
				ui.circle(cx - size * 0.2f, cy - size * 0.18f, size * 0.12f, withAlpha(0xFFFFFFFF, 0.9));
				ui.circle(cx + size * 0.18f, cy + size * 0.05f, size * 0.12f, withAlpha(0xFFFFFFFF, 0.9));
				ui.circle(cx, cy + size * 0.28f, size * 0.12f, withAlpha(0xFFFFFFFF, 0.9));
			}
		}
	}

	private void drawThemeTab(NanoUi ui, ThemePalette.Palette P) {
		ui.save();
		ui.scissor(CONTENT_X - 4.0f, GRID_Y0 - 8.0f, CONTENT_W + 8.0f, GRID_BOTTOM - GRID_Y0 + 12.0f);
		ui.textLeft(NanoUi.monoFont(), 17.0f, CONTENT_X, GRID_Y0 + 10.0f, "Theme presets - click to apply", P.muted());
		for (int i = 0; i < ThemePalette.PRESETS.size(); i++) {
			drawPresetRow(ui, P, i);
		}
		List<ModuleState> tm = themeTabModules();
		if (!tm.isEmpty()) {
			float hy = GRID_Y0 + 30.0f + ThemePalette.PRESETS.size() * 52.0f + 16.0f;
			ui.textLeft(NanoUi.monoFont(), 17.0f, CONTENT_X, hy, "Theme modules", P.muted());
			for (ModuleState m : tm) {
				Rect r = themeModuleRowRect(m);
				if (r == null) {
					continue;
				}
				drawModuleRow(ui, P, m, r, false);
			}
		}
		ui.restore();
		drawGridScrollbar(ui, P);
	}

	private void drawPresetRow(NanoUi ui, ThemePalette.Palette P, int index) {
		ThemePalette.Palette preset = ThemePalette.PRESETS.get(index);
		Rect r = presetRowRect(index);
		boolean selected = ThemePalette.currentIndex() == index;
		boolean hover = r.contains(this.mouseX, this.mouseY);
		int fill = selected ? P.panelHover() : (hover ? withAlpha(P.cream(), 0.07) : P.panelHover());
		ui.roundedRect(r.x(), r.y(), r.w(), r.h(), 10.0f, fill);
		ui.roundedRectOutline(r.x(), r.y(), r.w(), r.h(), 10.0f, 1.5f, selected ? withAlpha(P.cream(), 0.6) : P.line());
		// Aspirin theme-preset entries: 8px dot + name.
		ui.circle(r.x() + 26.0f, r.y() + r.h() / 2.0f, 10.0f, preset.cream());
		ui.circleOutline(r.x() + 26.0f, r.y() + r.h() / 2.0f, 10.0f, 1.5f, P.line());
		ui.textLeft(NanoUi.monoBoldFont(), 19.0f, r.x() + 48.0f, r.y() + 7.0f, preset.display(), selected ? P.text() : P.muted());
		ui.textLeft(NanoUi.monoFont(), 14.5f, r.x() + 48.0f, r.y() + 29.0f, "bg - panel - accent", P.dim());
		if (selected) {
			float checkX = r.x() + r.w() - 18.0f;
			float checkY = r.y() + r.h() / 2.0f;
			ui.polyline(new float[]{checkX - 9.0f, checkY, checkX - 2.0f, checkY + 7.0f, checkX + 10.0f, checkY - 9.0f}, false, 2.6f, P.cream());
		}
	}

	private void drawModuleRow(NanoUi ui, ThemePalette.Palette P, ModuleState m, Rect r, boolean showCategory) {
		boolean hover = r.contains(this.mouseX, this.mouseY);
		ui.roundedRect(r.x(), r.y(), r.w(), r.h(), 10.0f, hover ? P.panelHover() : P.panel());
		ui.roundedRectOutline(r.x(), r.y(), r.w(), r.h(), 10.0f, 1.5f, P.line());
		String name = m.name() + (showCategory ? "  -  " + m.def.category().title : "");
		ui.textLeft(NanoUi.monoBoldFont(), 19.0f, r.x() + 18.0f, r.y() + 7.0f, name, P.text());
		ui.textLeft(NanoUi.monoFont(), 14.5f, r.x() + 18.0f, r.y() + 29.0f, m.def.desc(), P.muted());
		Rect pill = new Rect(r.x() + r.w() - 16.0f - 52.0f, r.y() + (r.h() - 26.0f) / 2.0f, 52.0f, 26.0f);
		drawAspirinPill(ui, pill, m.toggleAnim, P);
	}

	private void drawKeybindsPage(NanoUi ui, ThemePalette.Palette P) {
		ui.save();
		ui.scissor(CONTENT_X - 4.0f, GRID_Y0 - 8.0f, CONTENT_W + 8.0f, GRID_BOTTOM - GRID_Y0 + 12.0f);
		List<ModuleState> entries = filteredModules();
		if (entries.isEmpty()) {
			ui.textMid(NanoUi.monoFont(), 19.0f, CONTENT_X + CONTENT_W / 2.0f, GRID_Y0 + 44.0f,
				"No modules match \"" + this.query + "\"", P.muted(), NanoUi.ALIGN_CENTER);
		} else {
			for (ModuleState m : entries) {
				Rect r = keybindRowRect(m);
				boolean hover = r.contains(this.mouseX, this.mouseY);
				ui.roundedRect(r.x(), r.y(), r.w(), r.h(), 10.0f, hover ? P.panelHover() : P.panel());
				ui.roundedRectOutline(r.x(), r.y(), r.w(), r.h(), 10.0f, 1.5f, P.line());
				ui.textLeft(NanoUi.monoBoldFont(), 19.0f, r.x() + 18.0f, r.y() + 7.0f, m.name(), P.text());
				ui.textLeft(NanoUi.monoFont(), 14.5f, r.x() + 18.0f, r.y() + 29.0f,
					m.def.category().title + " - " + m.def.desc(), P.muted());
				String label = this.bindingModule == m ? "[ ... ]"
					: (m.keybind >= 0 ? KeyNames.getKeyName(m.keybind) : "Unbound");
				float labelW = ui.textWidth(NanoUi.monoFont(), 17.0f, label) + 28.0f;
				float chipX = r.x() + r.w() - 16.0f - labelW;
				float chipY = r.y() + (r.h() - 32.0f) / 2.0f;
				ui.roundedRect(chipX, chipY, labelW, 32.0f, 9.0f, P.panelHover());
				ui.roundedRectOutline(chipX, chipY, labelW, 32.0f, 9.0f, 1.5f,
					this.bindingModule == m ? P.cream() : P.line());
				ui.textMid(NanoUi.monoFont(), 17.0f, chipX + labelW / 2.0f, chipY + 17.0f, label,
					this.bindingModule == m ? P.cream() : P.text(), NanoUi.ALIGN_CENTER);
			}
		}
		ui.restore();
		drawGridScrollbar(ui, P);
		if (this.bindingModule != null) {
			String text = "Press a key for " + this.bindingModule.name() + "  -  Esc to clear  -  Click to cancel";
			float tw = ui.textWidth(NanoUi.monoFont(), 17.0f, text);
			float bx = CONTENT_X + (CONTENT_W - tw - 36.0f) / 2.0f;
			float by = GRID_BOTTOM - 52.0f;
			ui.roundedRect(bx, by, tw + 36.0f, 38.0f, 10.0f, P.panelHover());
			ui.roundedRectOutline(bx, by, tw + 36.0f, 38.0f, 10.0f, 1.5f, withAlpha(P.cream(), 0.6));
			ui.textMid(NanoUi.monoFont(), 17.0f, bx + (tw + 36.0f) / 2.0f, by + 20.0f, text, P.text(), NanoUi.ALIGN_CENTER);
		}
	}

	private void drawGeneralPage(NanoUi ui, ThemePalette.Palette P) {
		float x = CONTENT_X;
		float y = GRID_Y0 + 6.0f;
		float w = Math.min(CONTENT_W, 680.0f);
		ui.textLeft(NanoUi.monoFont(), 17.0f, x, y, "Client settings", P.muted());
		y += 22.0f;
		// Font choice row (Monocraft vs Minecraft font).
		float rowH = 64.0f;
		ui.roundedRect(x, y, w, rowH, 12.0f, P.panelHover());
		ui.roundedRectOutline(x, y, w, rowH, 12.0f, 1.5f, P.line());
		ui.textLeft(NanoUi.monoBoldFont(), 19.0f, x + 18.0f, y + 11.0f, "Font", P.text());
		ui.textLeft(NanoUi.monoFont(), 15.0f, x + 18.0f, y + 35.0f, "GUI font - Monocraft or Minecraft's built-in font", P.muted());
		String fontLabel = NanoUi.usingMonocraft() ? "Monocraft" : "Minecraft";
		float chipW = ui.textWidth(NanoUi.monoFont(), 17.0f, fontLabel) + 28.0f;
		float chipX = x + w - 16.0f - chipW;
		float chipY = y + (rowH - 34.0f) / 2.0f;
		ui.roundedRect(chipX, chipY, chipW, 34.0f, 9.0f, P.bg());
		ui.roundedRectOutline(chipX, chipY, chipW, 34.0f, 9.0f, 1.5f, P.line());
		ui.textMid(NanoUi.monoFont(), 17.0f, chipX + chipW / 2.0f, chipY + 18.0f, fontLabel, P.text(), NanoUi.ALIGN_CENTER);
		// click zone handled in mouseClicked via fontChipRect()
		y += rowH + 14.0f;
		ui.textLeft(NanoUi.monoFont(), 15.5f, x, y, "Press Right Shift anywhere to open this GUI. Clicking a module card toggles it; right-click (or the gear) opens its settings.", P.dim());
	}

	private Rect fontChipRect() {
		float x = CONTENT_X;
		float y = GRID_Y0 + 6.0f + 22.0f;
		float w = Math.min(CONTENT_W, 680.0f);
		float chipW = 150.0f;
		return new Rect(x + w - 16.0f - chipW, y + (64.0f - 34.0f) / 2.0f, chipW, 34.0f);
	}

	private void drawPlaceholderPage(NanoUi ui, ThemePalette.Palette P, String name, String l1, String l2, String l3, String badge) {
		float x = drawEmblemCard(ui, P, CONTENT_X, GRID_Y0 + 4.0f, Math.min(CONTENT_W, 760.0f));
		float tx = x + 24.0f;
		float cy = GRID_Y0 + 4.0f + 96.0f;
		ui.textMid(NanoUi.monoBoldFont(), 25.0f, tx, cy - 34.0f, name, P.text(), NanoUi.ALIGN_LEFT);
		ui.textMid(NanoUi.monoFont(), 17.0f, tx, cy + 2.0f, l1, P.muted(), NanoUi.ALIGN_LEFT);
		ui.textMid(NanoUi.monoFont(), 17.0f, tx, cy + 26.0f, l2, P.muted(), NanoUi.ALIGN_LEFT);
		if (!l3.isEmpty()) {
			ui.textMid(NanoUi.monoFont(), 17.0f, tx, cy + 50.0f, l3, P.muted(), NanoUi.ALIGN_LEFT);
		}
		float bw = ui.textWidth(NanoUi.monoFont(), 15.0f, badge) + 24.0f;
		ui.roundedRect(tx, cy + 62.0f, bw, 30.0f, 8.0f, P.panel());
		ui.roundedRectOutline(tx, cy + 62.0f, bw, 30.0f, 8.0f, 1.0f, P.line());
		ui.textMid(NanoUi.monoFont(), 15.0f, tx + bw / 2.0f, cy + 77.0f, badge, P.muted(), NanoUi.ALIGN_CENTER);
	}

	private float drawEmblemCard(NanoUi ui, ThemePalette.Palette P, float x, float y, float w) {
		ui.roundedRect(x, y, w, 192.0f, RADIUS, P.panelHover());
		ui.roundedRectOutline(x, y, w, 192.0f, RADIUS, 1.5f, P.line());
		drawEmblem(ui, x + 96.0f, y + 96.0f, 34.0f, P.creamDim());
		return x + 150.0f;
	}

	private String ellipsizeUi(NanoUi ui, String font, float size, String s, float maxW) {
		if (ui.textWidth(font, size, s) <= maxW) {
			return s;
		}
		String suffix = "...";
		String cur = s;
		while (cur.length() > 3 && ui.textWidth(font, size, cur + suffix) > maxW) {
			cur = cur.substring(0, cur.length() - 1);
		}
		return cur + suffix;
	}

	private List<String> wrapTextUi(NanoUi ui, String font, float size, String s, float maxW) {
		List<String> out = new ArrayList<>();
		if (s == null || s.isEmpty()) {
			return out;
		}
		String[] words = s.split(" ");
		StringBuilder line = new StringBuilder();
		for (String word : words) {
			String candidate = line.length() == 0 ? word : line + " " + word;
			if (ui.textWidth(font, size, candidate) <= maxW || line.length() == 0) {
				if (line.length() > 0) {
					line.append(' ');
				}
				line.append(word);
			} else {
				out.add(line.toString());
				line = new StringBuilder(word);
			}
		}
		if (line.length() > 0) {
			out.add(line.toString());
		}
		return out;
	}

	// ---- settings panel (Aspirin SettingsPanel + SettingRenderer, ported) ----

	private void drawSettingsPanel(NanoUi ui, ThemePalette.Palette P) {
		ModuleState m = this.settingsModule;
		if (m == null || this.panelAnim <= 0.01) {
			return;
		}
		double a = this.panelAnim;
		Rect panel = panelRect();
		float slide = (float) (1.0 - a) * 30.0f;
		ui.save();
		ui.globalAlpha((float) a);
		ui.translate(slide, 0.0f);

		// Aspirin renderNvg glow behind the panel.
		ui.roundedRect(panel.x() - 6.0f, panel.y() - 6.0f, panel.w() + 12.0f, panel.h() + 12.0f, 18.0f,
			withAlpha(P.cream(), 0.08 * a));
		ui.roundedRect(panel.x(), panel.y(), panel.w(), panel.h(), 14.0f, P.panel());
		ui.roundedRectOutline(panel.x(), panel.y(), panel.w(), panel.h(), 14.0f, 2.0f, P.line());

		// Header: module name + close X.
		ui.textLeft(NanoUi.monoBoldFont(), 23.0f, panel.x() + PANEL_PAD_X, panel.y() + 15.0f, m.name(), P.text());
		Rect cr = panelCloseRect();
		int closeColor = cr.contains(this.mouseX, this.mouseY) ? P.text() : P.muted();
		float ccx = cr.x() + cr.w() / 2.0f;
		float ccy = cr.y() + cr.h() / 2.0f;
		ui.line(ccx - 7.0f, ccy - 7.0f, ccx + 7.0f, ccy + 7.0f, 2.2f, closeColor);
		ui.line(ccx + 7.0f, ccy - 7.0f, ccx - 7.0f, ccy + 7.0f, 2.2f, closeColor);
		ui.line(panel.x(), panel.y() + PANEL_HEADER_H, panel.x() + panel.w(), panel.y() + PANEL_HEADER_H, 1.5f, withAlpha(P.line(), 0.5));

		// Sub-header: Enable master pill (30x16 in Aspirin, scaled).
		float subY = panel.y() + PANEL_HEADER_H;
		ui.textLeft(NanoUi.monoFont(), 19.0f, panel.x() + PANEL_PAD_X, subY + 22.0f, "Enable", P.text());
		drawAspirinPill(ui, masterPillRect(), m.toggleAnim, P);
		ui.line(panel.x(), subY + PANEL_SUB_H, panel.x() + panel.w(), subY + PANEL_SUB_H, 1.5f, withAlpha(P.line(), 0.5));

		// Body rows.
		Rect body = panelBodyRect();
		ui.save();
		ui.scissor(body.x(), body.y(), body.w(), body.h());
		for (SettingsRow row : settingsRows()) {
			drawSettingRow(ui, P, row);
		}
		ui.restore();

		// Scrollbar (Aspirin: 3px cream thumb on a brighter track, min h 20).
		float contentH = panelContentHeight();
		if (contentH > body.h()) {
			float trackX = panel.x() + panel.w() - 8.0f;
			float thumbH = Math.max(20.0f, body.h() * (body.h() / contentH));
			double maxScroll = Math.max(1.0, contentH - body.h());
			float thumbY = body.y() + (body.h() - thumbH) * (float) (this.panelScroll / maxScroll);
			ui.roundedRect(trackX, thumbY, 3.0f, thumbH, 1.5f, withAlpha(P.cream(), 0.9));
		}
		ui.restore();
	}

	private void drawSettingRow(NanoUi ui, ThemePalette.Palette P, SettingsRow row) {
		SettingState s = row.state();
		Rect r = row.rect();
		boolean hover = r.contains(this.mouseX, this.mouseY);
		if (hover) {
			ui.roundedRect(r.x(), r.y(), r.w(), r.h(), 8.0f, ROW_HOVER_TINT);
		}
		float labelW = 250.0f;
		String label = ellipsizeUi(ui, NanoUi.monoFont(), 18.0f, s.def.name(), labelW);
		ui.textMid(NanoUi.monoFont(), 18.0f, r.x() + 4.0f, r.y() + SETTINGS_ROW_H / 2.0f - (s.def.kind() == ModuleCatalog.SettingKind.SLIDER ? 8.0f : 0.0f), label, P.text(), NanoUi.ALIGN_LEFT);

		switch (s.def.kind()) {
			case CHECKBOX -> drawCheckboxSetting(ui, P, s, r);
			case SLIDER -> drawSliderSetting(ui, P, s, r);
			case CYCLE -> drawCycleSetting(ui, P, s, r);
			case COLOR -> drawColorSetting(ui, P, s, r);
			case KEYBIND -> drawKeybindSetting(ui, P, s, r);
			case TEXT -> drawTextSetting(ui, P, s, r);
		}
	}

	private void drawCheckboxSetting(NanoUi ui, ThemePalette.Palette P, SettingState s, Rect r) {
		float w = 56.0f;
		float h = 32.0f;
		float x = r.x() + r.w() - w;
		float y = r.y() + (SETTINGS_ROW_H - h) / 2.0f;
		int track = s.checked ? P.cream() : TOGGLE_OFF;
		ui.roundedRect(x, y, w, h, 6.0f, track);
		float knobR = 12.0f;
		float kx = x + 6.0f + (w - 12.0f - knobR * 2.0f) * (s.checked ? 1.0f : 0.0f);
		ui.circle(kx + knobR, y + h / 2.0f, knobR, P.cream());
		ui.circle(kx + knobR, y + h / 2.0f, 5.0f, P.text());
	}

	private void drawSliderSetting(NanoUi ui, ThemePalette.Palette P, SettingState s, Rect r) {
		Rect track = sliderTrackRect(s);
		if (track == null) {
			return;
		}
		float cy = track.y() + track.h() / 2.0f;
		ui.roundedRect(track.x(), cy - 3.0f, track.w(), 6.0f, 3.0f, P.creamDim());
		float fillW = track.w() * (float) s.fraction();
		if (fillW > 1.0f) {
			ui.roundedRect(track.x(), cy - 3.0f, fillW, 6.0f, 3.0f, P.cream());
		}
		float thumbX = track.x() + fillW;
		ui.circle(thumbX, cy, 8.0f, P.text());
		// value at right, MUTED (Aspirin default alignment).
		ui.textMid(NanoUi.monoFont(), 17.0f, r.x() + r.w() - 4.0f, cy, s.displayValue(), P.muted(), NanoUi.ALIGN_RIGHT);
	}

	private void drawCycleSetting(NanoUi ui, ThemePalette.Palette P, SettingState s, Rect r) {
		float h = 32.0f;
		float y = r.y() + (SETTINGS_ROW_H - h) / 2.0f;
		float w = Math.max(120.0f, ui.textWidth(NanoUi.monoFont(), 17.0f, s.cycleValue()) + 48.0f);
		float x = r.x() + r.w() - w;
		ui.roundedRect(x, y, w, h, 6.0f, CYCLE_BG);
		ui.roundedRectOutline(x, y, w, h, 6.0f, 1.5f, P.line());
		ui.textMid(NanoUi.monoFont(), 17.0f, x + w / 2.0f, y + h / 2.0f, s.cycleValue(), P.text(), NanoUi.ALIGN_CENTER);
		if (r.contains(this.mouseX, this.mouseY)) {
			// arrows on hover
			drawChevron(ui, x - 14.0f, y + h / 2.0f - 2.0f, 10.0f, true, P.muted(), 1.8f);
		}
	}

	private void drawColorSetting(NanoUi ui, ThemePalette.Palette P, SettingState s, Rect r) {
		float swatch = 20.0f;
		float x = r.x() + r.w() - swatch - 90.0f;
		float y = r.y() + (SETTINGS_ROW_H - swatch) / 2.0f;
		ui.roundedRect(x, y, swatch, swatch, 4.0f, s.color);
		ui.roundedRectOutline(x, y, swatch, swatch, 4.0f, 1.0f, P.line());
		String hex = String.format(Locale.ROOT, "#%06X", s.color & 0xFFFFFF);
		ui.textLeft(NanoUi.monoFont(), 17.0f, x + swatch + 10.0f, y + 2.0f, hex, P.muted());
		if (this.colorPickerFor == s) {
			drawColorPicker(ui, P, s);
		}
	}

	private void drawColorPicker(NanoUi ui, ThemePalette.Palette P, SettingState s) {
		Rect picker = colorPickerRect(s);
		if (picker == null) {
			return;
		}
		ui.roundedRect(picker.x(), picker.y(), picker.w(), picker.h(), 10.0f, PICKER_BG);
		ui.roundedRectOutline(picker.x(), picker.y(), picker.w(), picker.h(), 10.0f, 1.5f, P.line());
		for (int i = 0; i < COLOR_PRESETS.length; i++) {
			Rect sw = colorSwatchRect(i);
			if (sw == null) {
				continue;
			}
			ui.roundedRect(sw.x(), sw.y(), sw.w(), sw.h(), 5.0f, COLOR_PRESETS[i]);
			if (COLOR_PRESETS[i] == s.color) {
				ui.roundedRectOutline(sw.x() - 2.0f, sw.y() - 2.0f, sw.w() + 4.0f, sw.h() + 4.0f, 6.0f, 2.0f, P.cream());
			}
		}
	}

	private void drawKeybindSetting(NanoUi ui, ThemePalette.Palette P, SettingState s, Rect r) {
		ModuleState m = this.settingsModule;
		boolean binding = this.bindingModule == m;
		String label = binding ? "[ ... ]" : (m.keybind >= 0 ? "[" + KeyNames.getKeyName(m.keybind) + "]" : "[ unbound ]");
		float h = 32.0f;
		float y = r.y() + (SETTINGS_ROW_H - h) / 2.0f;
		float w = Math.max(110.0f, ui.textWidth(NanoUi.monoFont(), 17.0f, label) + 28.0f);
		float x = r.x() + r.w() - w;
		ui.roundedRect(x, y, w, h, 6.0f, CYCLE_BG);
		ui.roundedRectOutline(x, y, w, h, 6.0f, 1.5f, binding ? P.cream() : P.line());
		ui.textMid(NanoUi.monoFont(), 17.0f, x + w / 2.0f, y + h / 2.0f, label,
			binding ? P.cream() : P.text(), NanoUi.ALIGN_CENTER);
	}

	private void drawTextSetting(NanoUi ui, ThemePalette.Palette P, SettingState s, Rect r) {
		float h = 32.0f;
		float y = r.y() + (SETTINGS_ROW_H - h) / 2.0f;
		float w = Math.max(150.0f, ui.textWidth(NanoUi.monoFont(), 17.0f, s.text.isEmpty() ? "empty" : s.text) + 28.0f);
		w = Math.min(w, r.w() - 260.0f);
		float x = r.x() + r.w() - w;
		ui.roundedRect(x, y, w, h, 6.0f, TEXT_EMPTY_BG);
		ui.roundedRectOutline(x, y, w, h, 6.0f, 1.5f, this.textEdit == s ? P.cream() : P.line());
		String shown = s.text.isEmpty() ? "(empty)" : s.text;
		int color = s.text.isEmpty() && this.textEdit != s ? P.muted() : P.text();
		ui.save();
		ui.scissor(x + 8.0f, y, w - 16.0f, h);
		ui.textMid(NanoUi.monoFont(), 17.0f, x + 10.0f, y + h / 2.0f, shown, color, NanoUi.ALIGN_LEFT);
		ui.restore();
	}

	// ------------------------------------------------------------ fallback (GuiGraphics)

	private void drawFallback(GuiGraphics graphics) {
		Transform t = computeTransform();
		if (graphics == null || t.fbW() <= 0 || t.fbH() <= 0 || t.guiW() <= 0 || t.guiH() <= 0) {
			return;
		}
		ThemePalette.Palette P = pal();

		graphics.fill(0, 0, t.guiW(), t.guiH(), DIM_BG);
		// Use gui-space coords transformed manually via fill() (integer GUI px).
		int ox = gx(t, 0.0f);
		int oy = gy(t, 0.0f);
		int dw = Math.round(DW * t.scale());
		int dh = Math.round(DH * t.scale());
		gFill(graphics, ox, oy, dw, dh, P.panel());
		gOutline(graphics, ox, oy, dw, dh, P.line());
		gFillR(graphics, t, 0.0f, 0.0f, SIDEBAR_W, DH, P.bg());
		gFillR(graphics, t, SIDEBAR_W - 1.0f, 16.0f, 2.0f, DH - 32.0f, withAlpha(P.line(), 0.5));

		// Sidebar texts.
		gText(graphics, NanoUi.monoBoldFont(), 27.0f, t, "FABLE", 72.0f, 46.0f, P.cream());
		gText(graphics, NanoUi.monoFont(), 15.0f, t, "Just what the doctor ordered.", 24.0f, 80.0f, P.creamDim());
		Rect sr = sidebarSearchRect();
		gFillR(graphics, t, sr.x(), sr.y(), sr.w(), sr.h(), P.panelHover());
		gOutlineR(graphics, t, sr.x(), sr.y(), sr.w(), sr.h(), this.focus == FocusBox.SIDEBAR ? P.creamDim() : P.line());
		gText(graphics, NanoUi.monoFont(), 20.0f, t, "/", sr.x() + 20.0f, sr.y() + sr.h() / 2.0f, P.creamDim());
		{
			String shown = this.query.isEmpty() ? "Search" : this.query;
			gText(graphics, NanoUi.monoFont(), 20.0f, t, shown, sr.x() + 36.0f, sr.y() + sr.h() / 2.0f,
				this.query.isEmpty() && this.focus != FocusBox.SIDEBAR ? P.muted() : P.text());
		}
		gText(graphics, NanoUi.monoFont(), 14.0f, t, "MODS & OPTIONS", 24.0f, navRect(Section.MODULES).y() - 28.0f, P.dim());
		gText(graphics, NanoUi.monoFont(), 14.0f, t, "CLIENT", 24.0f, navRect(Section.GENERAL).y() - 28.0f, P.dim());
		for (Section s : Section.values()) {
			Rect r = navRect(s);
			boolean active = this.section == s;
			if (active) {
				gFillR(graphics, t, r.x(), r.y(), r.w(), r.h(), P.panelHover());
			}
			gText(graphics, NanoUi.monoFont(), 21.0f, t, s.title, r.x() + 48.0f, r.y() + r.h() / 2.0f, active ? P.text() : P.muted());
		}
		Rect uc = new Rect(14.0f, DH - 140.0f, SIDEBAR_W - 28.0f, 64.0f);
		gFillR(graphics, t, uc.x(), uc.y(), uc.w(), uc.h(), P.panelHover());
		gOutlineR(graphics, t, uc.x(), uc.y(), uc.w(), uc.h(), P.line());
		gText(graphics, NanoUi.monoFont(), 20.0f, t, "Player", uc.x() + 66.0f, uc.y() + 12.0f, P.text());
		gText(graphics, NanoUi.monoFont(), 15.0f, t, "Fabric - 1.21.11", uc.x() + 66.0f, uc.y() + 38.0f, P.muted());
		gText(graphics, NanoUi.monoFont(), 14.0f, t, "Right Shift to close", 22.0f, DH - 62.0f, P.dim());
		gText(graphics, NanoUi.monoFont(), 14.0f, t, "Fable 0.4.0", 22.0f, DH - 38.0f, P.dim());

		// Header / tabs / content.
		drawHeaderFallback(graphics, t, P);
		switch (this.section) {
			case MODULES -> {
				drawTabsFallback(graphics, t, P);
				if (this.tab == Tab.THEME) {
					drawThemeTabFallback(graphics, t, P);
				} else {
					drawModulesGridFallback(graphics, t, P);
				}
			}
			case KEYBINDS -> drawKeybindsFallback(graphics, t, P);
			case GENERAL -> drawGeneralFallback(graphics, t, P);
			case PROFILES -> drawPlaceholderFallback(graphics, t, P, "Profiles");
			case FRIENDS -> drawPlaceholderFallback(graphics, t, P, "Friends");
			case WAYPOINTS -> drawPlaceholderFallback(graphics, t, P, "Waypoints");
			case EDIT_HUD -> drawPlaceholderFallback(graphics, t, P, "Edit HUD");
		}
		drawSettingsPanelFallback(graphics, t, P);
	}

	private int gx(Transform t, float designX) {
		return (int) Math.round(t.offX() + designX * t.scale());
	}

	private int gy(Transform t, float designY) {
		return (int) Math.round(t.offY() + designY * t.scale());
	}

	private void gFill(GuiGraphics graphics, int x, int y, int w, int h, int argb) {
		if (w <= 0 || h <= 0) return;
		graphics.fill(x, y, x + w, y + h, argb);
	}

	private void gOutline(GuiGraphics graphics, int x, int y, int w, int h, int argb) {
		if (w <= 0 || h <= 0) return;
		graphics.fill(x, y, x + w, y + 1, argb);
		graphics.fill(x, y + h - 1, x + w, y + h, argb);
		graphics.fill(x, y, x + 1, y + h, argb);
		graphics.fill(x + w - 1, y, x + w, y + h, argb);
	}

	private void gFillR(GuiGraphics graphics, Transform t, float x, float y, float w, float h, int argb) {
		gFill(graphics, gx(t, x), gy(t, y), Math.round(w * t.scale()), Math.round(h * t.scale()), argb);
	}

	private void gOutlineR(GuiGraphics graphics, Transform t, float x, float y, float w, float h, int argb) {
		gOutline(graphics, gx(t, x), gy(t, y), Math.round(w * t.scale()), Math.round(h * t.scale()), argb);
	}

	private void gText(GuiGraphics graphics, String font, float size, Transform t, String s, float designX, float designY, int argb) {
		// Fallback uses the vanilla font (Monocraft only sizes via NanoVG).
		int ix = gx(t, designX);
		int iy = gy(t, designY) - 3;
		graphics.drawString(this.font, s, ix, iy, argb, false);
	}

	private void drawHeaderFallback(GuiGraphics graphics, Transform t, ThemePalette.Palette P) {
		float cy = HEADER_Y + HEADER_H / 2.0f;
		gText(graphics, NanoUi.monoBoldFont(), 29.0f, t, this.section.title, CONTENT_X + 96.0f, cy, P.text());
		gText(graphics, NanoUi.monoFont(), 20.0f, t, "<", backRect().x() + 12.0f, cy, P.muted());
		gText(graphics, NanoUi.monoFont(), 20.0f, t, ">", fwdRect().x() + 12.0f, cy, P.muted());
		if (this.section == Section.MODULES) {
			Rect fr = filterRect();
			gFillR(graphics, t, fr.x(), fr.y(), fr.w(), fr.h(), P.panelHover());
			gOutlineR(graphics, t, fr.x(), fr.y(), fr.w(), fr.h(), this.focus == FocusBox.HEADER ? P.creamDim() : P.line());
			String shown = this.query.isEmpty() ? "Filter mods" : this.query;
			gText(graphics, NanoUi.monoFont(), 19.0f, t, shown, fr.x() + 16.0f, cy,
				this.query.isEmpty() && this.focus != FocusBox.HEADER ? P.muted() : P.text());
			Rect sr = sortRect();
			gFillR(graphics, t, sr.x(), sr.y(), sr.w(), sr.h(), P.panelHover());
			gOutlineR(graphics, t, sr.x(), sr.y(), sr.w(), sr.h(), P.line());
			gText(graphics, NanoUi.monoFont(), 19.0f, t, this.sortMode.label, sr.x() + 16.0f, cy, P.text());
		}
		gText(graphics, NanoUi.monoFont(), 20.0f, t, "x", closeRect().x() + 12.0f, cy, P.muted());
	}

	private void drawTabsFallback(GuiGraphics graphics, Transform t, ThemePalette.Palette P) {
		for (TabRect tr : tabRects()) {
			boolean active = this.tab == tr.tab();
			gText(graphics, NanoUi.monoFont(), 21.0f, t, tr.tab().title, tr.x(), TAB_Y + 14.0f, active ? P.text() : P.muted());
			gText(graphics, NanoUi.monoFont(), 17.0f, t, String.valueOf(tabCount(tr.tab())), tr.x() + 90.0f, TAB_Y + 15.0f,
				tabAnyEnabled(tr.tab()) ? P.creamDim() : P.dim());
			if (active) {
				gFillR(graphics, t, tr.x(), TAB_Y + 28.0f, tr.w(), 3.0f, P.cream());
			}
		}
	}

	private void drawModulesGridFallback(GuiGraphics graphics, Transform t, ThemePalette.Palette P) {
		graphics.enableScissor(gx(t, CONTENT_X - 4.0f), gy(t, GRID_Y0 - 8.0f),
			gx(t, CONTENT_RIGHT + 4.0f), gy(t, GRID_BOTTOM + 4.0f));
		List<ModuleState> entries = filteredModules();
		if (entries.isEmpty()) {
			String msg = this.query.isEmpty() ? "No modules in this category." : "No modules match \"" + this.query + "\"";
			gText(graphics, NanoUi.monoFont(), 19.0f, t, msg, CONTENT_X + 8.0f, GRID_Y0 + 44.0f, P.muted());
		} else {
			for (CardRect card : cardRects(entries)) {
				ModuleState m = card.module();
				gFillR(graphics, t, card.x(), card.y(), CARD_W, CARD_H, P.panelHover());
				gOutlineR(graphics, t, card.x(), card.y(), CARD_W, CARD_H, P.line());
				gFillR(graphics, t, card.x() + 16.0f, card.y() + 16.0f, 46.0f, 46.0f, m.enabled ? P.cream() : P.creamDim());
				gText(graphics, NanoUi.monoBoldFont(), 21.0f, t, m.name(), card.x() + 76.0f, card.y() + 21.0f, P.text());
				gText(graphics, NanoUi.monoFont(), 15.5f, t, m.def.desc(), card.x() + 18.0f, card.y() + 78.0f, P.muted());
				Rect pill = pillRect(card);
				gFillR(graphics, t, pill.x(), pill.y(), pill.w(), pill.h(), m.enabled ? P.cream() : PILL_TRACK_OFF);
				Rect star = starRect(card);
				gText(graphics, NanoUi.monoFont(), 17.0f, t, m.favorite ? "*" : "-", star.x() + 10.0f, star.y() + 8.0f,
					m.favorite ? P.cream() : P.dim());
				String keyLabel = m.keybind >= 0 ? KeyNames.getKeyName(m.keybind) : "Unbound";
				gText(graphics, NanoUi.monoFont(), 15.0f, t, keyLabel, star.x() + star.w() + 10.0f, star.y() + 8.0f, P.muted());
			}
		}
		graphics.disableScissor();
	}

	private void drawThemeTabFallback(GuiGraphics graphics, Transform t, ThemePalette.Palette P) {
		graphics.enableScissor(gx(t, CONTENT_X - 4.0f), gy(t, GRID_Y0 - 8.0f),
			gx(t, CONTENT_RIGHT + 4.0f), gy(t, GRID_BOTTOM + 4.0f));
		gText(graphics, NanoUi.monoFont(), 17.0f, t, "Theme presets - click to apply", CONTENT_X, GRID_Y0 + 10.0f, P.muted());
		for (int i = 0; i < ThemePalette.PRESETS.size(); i++) {
			ThemePalette.Palette preset = ThemePalette.PRESETS.get(i);
			Rect r = presetRowRect(i);
			boolean selected = ThemePalette.currentIndex() == i;
			gFillR(graphics, t, r.x(), r.y(), r.w(), r.h(), P.panelHover());
			gOutlineR(graphics, t, r.x(), r.y(), r.w(), r.h(), selected ? P.cream() : P.line());
			gText(graphics, NanoUi.monoBoldFont(), 19.0f, t, preset.display(), r.x() + 48.0f, r.y() + 7.0f, selected ? P.text() : P.muted());
		}
		for (ModuleState m : themeTabModules()) {
			Rect r = themeModuleRowRect(m);
			if (r == null) continue;
			gFillR(graphics, t, r.x(), r.y(), r.w(), r.h(), P.panel());
			gOutlineR(graphics, t, r.x(), r.y(), r.w(), r.h(), P.line());
			gText(graphics, NanoUi.monoBoldFont(), 19.0f, t, m.name(), r.x() + 18.0f, r.y() + 7.0f, P.text());
		}
		graphics.disableScissor();
	}

	private void drawKeybindsFallback(GuiGraphics graphics, Transform t, ThemePalette.Palette P) {
		graphics.enableScissor(gx(t, CONTENT_X - 4.0f), gy(t, GRID_Y0 - 8.0f),
			gx(t, CONTENT_RIGHT + 4.0f), gy(t, GRID_BOTTOM + 4.0f));
		for (ModuleState m : filteredModules()) {
			Rect r = keybindRowRect(m);
			gFillR(graphics, t, r.x(), r.y(), r.w(), r.h(), P.panel());
			gOutlineR(graphics, t, r.x(), r.y(), r.w(), r.h(), P.line());
			gText(graphics, NanoUi.monoBoldFont(), 19.0f, t, m.name(), r.x() + 18.0f, r.y() + 7.0f, P.text());
			String label = this.bindingModule == m ? "[ ... ]" : (m.keybind >= 0 ? KeyNames.getKeyName(m.keybind) : "Unbound");
			gText(graphics, NanoUi.monoFont(), 17.0f, t, label, r.x() + r.w() - 160.0f, r.y() + 14.0f, P.text());
		}
		graphics.disableScissor();
	}

	private void drawGeneralFallback(GuiGraphics graphics, Transform t, ThemePalette.Palette P) {
		float x = CONTENT_X;
		float y = GRID_Y0 + 6.0f;
		gText(graphics, NanoUi.monoFont(), 17.0f, t, "Client settings", x, y, P.muted());
		y += 22.0f;
		float w = Math.min(CONTENT_W, 680.0f);
		gFillR(graphics, t, x, y, w, 64.0f, P.panelHover());
		gOutlineR(graphics, t, x, y, w, 64.0f, P.line());
		gText(graphics, NanoUi.monoBoldFont(), 19.0f, t, "Font", x + 18.0f, y + 11.0f, P.text());
		gText(graphics, NanoUi.monoFont(), 15.0f, t, "GUI font - Monocraft or Minecraft's built-in font", x + 18.0f, y + 35.0f, P.muted());
		String fontLabel = NanoUi.usingMonocraft() ? "Monocraft" : "Minecraft";
		gText(graphics, NanoUi.monoFont(), 17.0f, t, fontLabel, x + w - 140.0f, y + 24.0f, P.text());
		gText(graphics, NanoUi.monoFont(), 15.5f, t, "Press Right Shift anywhere to open this GUI.", x, y + 96.0f, P.dim());
	}

	private void drawPlaceholderFallback(GuiGraphics graphics, Transform t, ThemePalette.Palette P, String name) {
		gFillR(graphics, t, CONTENT_X, GRID_Y0 + 4.0f, Math.min(CONTENT_W, 760.0f), 192.0f, P.panelHover());
		gOutlineR(graphics, t, CONTENT_X, GRID_Y0 + 4.0f, Math.min(CONTENT_W, 760.0f), 192.0f, P.line());
		gText(graphics, NanoUi.monoBoldFont(), 25.0f, t, name, CONTENT_X + 174.0f, GRID_Y0 + 66.0f, P.text());
		gText(graphics, NanoUi.monoFont(), 17.0f, t, "Coming soon.", CONTENT_X + 174.0f, GRID_Y0 + 100.0f, P.muted());
	}

	private void drawSettingsPanelFallback(GuiGraphics graphics, Transform t, ThemePalette.Palette P) {
		ModuleState m = this.settingsModule;
		if (m == null || this.panelAnim <= 0.01) {
			return;
		}
		Rect panel = panelRect();
		gFillR(graphics, t, panel.x(), panel.y(), panel.w(), panel.h(), P.panel());
		gOutlineR(graphics, t, panel.x(), panel.y(), panel.w(), panel.h(), P.line());
		gText(graphics, NanoUi.monoBoldFont(), 23.0f, t, m.name(), panel.x() + PANEL_PAD_X, panel.y() + 15.0f, P.text());
		gText(graphics, NanoUi.monoFont(), 19.0f, t, "Enable", panel.x() + PANEL_PAD_X, panel.y() + PANEL_HEADER_H + 22.0f, P.text());
		Rect pill = masterPillRect();
		gFillR(graphics, t, pill.x(), pill.y(), pill.w(), pill.h(), m.enabled ? P.cream() : PILL_TRACK_OFF);
		Rect body = panelBodyRect();
		graphics.enableScissor(gx(t, body.x()), gy(t, body.y()), gx(t, body.x() + body.w()), gy(t, body.y() + body.h()));
		for (SettingsRow row : settingsRows()) {
			SettingState s = row.state();
			Rect r = row.rect();
			gText(graphics, NanoUi.monoFont(), 18.0f, t, s.def.name(), r.x() + 4.0f, r.y() + SETTINGS_ROW_H / 2.0f, P.text());
			switch (s.def.kind()) {
				case CHECKBOX -> gText(graphics, NanoUi.monoFont(), 17.0f, t, s.checked ? "[x]" : "[ ]",
					r.x() + r.w() - 60.0f, r.y() + 14.0f, s.checked ? P.cream() : P.muted());
				case SLIDER -> {
					Rect track = sliderTrackRect(s);
					if (track != null) {
						gFillR(graphics, t, track.x(), track.y(), track.w(), track.h(), P.creamDim());
						gFillR(graphics, t, track.x(), track.y(), track.w() * (float) s.fraction(), track.h(), P.cream());
					}
					gText(graphics, NanoUi.monoFont(), 17.0f, t, s.displayValue(), r.x() + r.w() - 90.0f, r.y() + 8.0f, P.muted());
				}
				case CYCLE -> gText(graphics, NanoUi.monoFont(), 17.0f, t, s.cycleValue(), r.x() + r.w() - 200.0f, r.y() + 14.0f, P.text());
				case COLOR -> {
					gFillR(graphics, t, r.x() + r.w() - 110.0f, r.y() + 12.0f, 20.0f, 20.0f, s.color);
					gText(graphics, NanoUi.monoFont(), 17.0f, t, String.format(Locale.ROOT, "#%06X", s.color & 0xFFFFFF),
						r.x() + r.w() - 80.0f, r.y() + 14.0f, P.muted());
				}
				case KEYBIND -> {
					String label = m.keybind >= 0 ? "[" + KeyNames.getKeyName(m.keybind) + "]" : "[ unbound ]";
					gText(graphics, NanoUi.monoFont(), 17.0f, t, label, r.x() + r.w() - 160.0f, r.y() + 14.0f, P.text());
				}
				case TEXT -> gText(graphics, NanoUi.monoFont(), 17.0f, t, s.text.isEmpty() ? "(empty)" : s.text,
					r.x() + r.w() - 220.0f, r.y() + 14.0f, P.muted());
			}
		}
		graphics.disableScissor();
	}

	// ------------------------------------------------------------ transform math

	private Transform computeTransform() {
		Minecraft mc = Minecraft.getInstance();
		Window window = mc.getWindow();
		int fbW = Math.max(1, window.getWidth());
		int fbH = Math.max(1, window.getHeight());
		int guiW = Math.max(1, window.getGuiScaledWidth());
		int guiH = Math.max(1, window.getGuiScaledHeight());
		float logicalW = (float) guiW;
		float logicalH = (float) guiH;
		float pixelRatio = Math.max(1.0f, fbW / (float) Math.max(1, guiW));
		float scale = Math.min(logicalW / DW, logicalH / DH);
		float offX = (logicalW - DW * scale) / 2.0f;
		float offY = (logicalH - DH * scale) / 2.0f;
		return new Transform(logicalW, logicalH, pixelRatio, scale, offX, offY, fbW, fbH, guiW, guiH);
	}

	private double toDesignX(double guiX, Transform t) {
		return (guiX - t.offX()) / t.scale();
	}

	private double toDesignY(double guiY, Transform t) {
		return (guiY - t.offY()) / t.scale();
	}

	private static boolean inside(double mx, double my, Rect r) {
		return r != null && r.contains(mx, my);
	}

	private static boolean inside(double mx, double my, float x, float y, float w, float h) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
	}
}
