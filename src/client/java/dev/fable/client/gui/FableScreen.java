package dev.fable.client.gui;

import dev.fable.Fable;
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
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Fable's Right Shift GUI, NanoVG edition (docs/DESIGN.md §3 layout,
 * OneClient-style presentation): dark panel, sidebar with salmon active
 * pill, header (history arrows, title, filter, sort, close), category
 * tabs with counts, and a 4-column module card grid.
 *
 * <p>Rendering is NanoVG at the front-buffer swap (see NanoHook) in a
 * fixed 1560x860 design space scaled to the window; this Screen's vanilla
 * {@code render} only captures the mouse position. Cards are driven by
 * the preview catalog below (names/categories from DESIGN §5): toggling,
 * favouriting, filtering, sorting and scrolling are all real behaviour
 * over that data, but the entries have no gameplay effect yet — real
 * modules replace the catalog entries as they land.</p>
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

	private static final float HEADER_Y = 22.0f;
	private static final float TAB_Y = 94.0f;
	private static final float GRID_Y0 = 132.0f;
	private static final float GRID_BOTTOM = DH - 24.0f;
	private static final float CARD_GAP = 20.0f;
	private static final float CARD_W = (CONTENT_W - CARD_GAP * 3.0f) / 4.0f;
	private static final float CARD_H = 172.0f;
	private static final float STRIP_H = 50.0f;

	// Palette — OneClient-style slate + salmon (docs/DESIGN.md §3, user override).
	private static final int COLOR_DIM = 0x99000000;
	private static final int COLOR_PANEL = 0xFF282A38;
	private static final int COLOR_SIDEBAR = 0xFF23242F;
	private static final int COLOR_CARD = 0xFF353747;
	private static final int COLOR_CARD_HOVER = 0xFF404254;
	private static final int COLOR_STRIP_OFF = 0xFF3F4152;
	private static final int COLOR_CHIP = 0xFF3B3D4E;
	private static final int COLOR_INPUT = 0xFF2B2C3A;
	private static final int COLOR_BORDER = 0xFF3A3C4C;
	private static final int COLOR_SALMON = 0xFFE88A7C;
	private static final int COLOR_SALMON_TEXT = 0xFF38262A;
	private static final int COLOR_TEXT = 0xFFF0F1F5;
	private static final int COLOR_MUTED = 0xFFA6A9B8;
	private static final int COLOR_FAINT = 0xFF7A7D8C;
	private static final int COLOR_ICON = 0xFFD9DCE6;
	private static final int COLOR_DISABLED = 0xFF55586A;
	private static final int COLOR_FAV = 0xFFFFD166;

	enum Section {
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

	enum Category {
		ALL("All"),
		FAVORITES("Favorites"),
		COMBAT("Combat"),
		MOVEMENT("Movement"),
		RENDER("Render"),
		PLAYER("Player"),
		WORLD("World"),
		HUD("HUD"),
		MISC("Misc");

		final String title;

		Category(String title) {
			this.title = title;
		}
	}

	enum SortMode {
		RECOMMENDED("Recommended order"),
		NAME("Name A-Z"),
		RECENT("Recently used");

		final String label;

		SortMode(String label) {
			this.label = label;
		}
	}

	private record Entry(String name, Category category, String icon, boolean enabledByDefault) {
	}

	private record CardRect(Entry entry, float x, float y) {
	}

	private record Transform(float logicalW, float logicalH, float pixelRatio, float scale,
							 float offX, float offY, int fbW, int fbH, int guiW, int guiH) {
	}

	// Preview catalog: DESIGN §5 MVP names. Entries gain real behaviour
	// (module implementations) one by one; the GUI data model stays.
	private static final List<Entry> CATALOG = List.of(
		new Entry("Totem Counter", Category.COMBAT, "totem", true),
		new Entry("Pop List", Category.COMBAT, "list", false),
		new Entry("Auto Totem", Category.COMBAT, "totem", false),
		new Entry("Sprint", Category.MOVEMENT, "chevrons", true),
		new Entry("NoFall", Category.MOVEMENT, "noFall", false),
		new Entry("ESP", Category.RENDER, "eye", true),
		new Entry("Tracers", Category.RENDER, "crosshair", false),
		new Entry("Waypoints", Category.RENDER, "pin", true),
		new Entry("Block Highlight", Category.RENDER, "cube", false),
		new Entry("Freecam", Category.RENDER, "camera", false),
		new Entry("Zoom", Category.RENDER, "zoom", true),
		new Entry("No Render", Category.RENDER, "noRender", false),
		new Entry("AutoEat", Category.PLAYER, "apple", false),
		new Entry("AutoTool", Category.PLAYER, "hammer", false),
		new Entry("Refill", Category.PLAYER, "refill", false),
		new Entry("Queue Status", Category.WORLD, "clock", true),
		new Entry("Coord Paste", Category.WORLD, "coords", false),
		new Entry("Coordinates", Category.HUD, "coords", true),
		new Entry("FPS / Ping", Category.HUD, "pulse", true),
		new Entry("Armor HUD", Category.HUD, "armor", false),
		new Entry("Potion Effects", Category.HUD, "potion", false),
		new Entry("Module List", Category.HUD, "list", false),
		new Entry("Friends List", Category.HUD, "friends", false),
		new Entry("Chat Timestamps", Category.MISC, "chat", false),
		new Entry("Panic", Category.MISC, "panic", false)
	);

	private static final Section[] MAIN_NAV = {
		Section.MODULES, Section.PROFILES, Section.FRIENDS, Section.KEYBINDS, Section.WAYPOINTS
	};

	private Section section = Section.MODULES;
	private Category category = Category.ALL;
	private SortMode sortMode = SortMode.RECOMMENDED;
	private String query = "";
	private boolean searchFocused;

	private final Set<String> enabled = new HashSet<>();
	private final Set<String> favorites = new HashSet<>();
	private final List<String> recent = new ArrayList<>();
	private final Deque<Section> backStack = new ArrayDeque<>();
	private final Deque<Section> forwardStack = new ArrayDeque<>();

	private float scrollTarget;
	private float scrollCurrent;
	private int lastMouseGuiX;
	private int lastMouseGuiY;
	private float mouseX = -1000.0f;
	private float mouseY = -1000.0f;
	private long openedAt = System.nanoTime();
	private long lastNano;

	public FableScreen() {
		super(Component.literal("Fable"));
		for (Entry e : CATALOG) {
			if (e.enabledByDefault()) {
				this.enabled.add(e.name);
			}
		}
	}

	// ------------------------------------------------------------ vanilla Screen (input capture only)

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		// NanoVG normally draws later, at the front-buffer swap (see NanoHook);
		// this method only needs to remember where the mouse is. But when
		// NanoVG cannot draw (no OpenGL context, e.g. Vulkan backend, or the
		// swap hooks never fire), draw here via GuiGraphics instead — the
		// user would otherwise just see the blurred game background.
		this.lastMouseGuiX = mouseX;
		this.lastMouseGuiY = mouseY;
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

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() != 0) {
			return super.mouseClicked(event, doubleClick);
		}
		Transform t = computeTransform();
		double mx = toDesignX(event.x(), t);
		double my = toDesignY(event.y(), t);

		if (inside(mx, my, closeRect())) {
			this.onClose();
			return true;
		}
		if (this.section == Section.MODULES && inside(mx, my, filterRect())) {
			this.searchFocused = true;
			return true;
		}
		if (inside(mx, my, sidebarSearchRect())) {
			this.searchFocused = true;
			return true;
		}
		if (inside(mx, my, backRect())) {
			goBack();
			this.searchFocused = false;
			return true;
		}
		if (inside(mx, my, forwardRect())) {
			goForward();
			this.searchFocused = false;
			return true;
		}
		if (this.section == Section.MODULES && inside(mx, my, sortRect())) {
			this.sortMode = SortMode.values()[(this.sortMode.ordinal() + 1) % SortMode.values().length];
			this.searchFocused = false;
			return true;
		}
		for (Section s : Section.values()) {
			if (inside(mx, my, navRect(s))) {
				setSection(s);
				this.searchFocused = false;
				return true;
			}
		}
		if (this.section == Section.MODULES) {
			for (TabRect tab : tabRects()) {
				if (inside(mx, my, tab.x(), TAB_Y, tab.w(), 26.0f)) {
					this.category = tab.category();
					this.scrollTarget = 0.0f;
					this.scrollCurrent = 0.0f;
					this.searchFocused = false;
					return true;
				}
			}
			for (CardRect card : cardRects()) {
				Entry e = card.entry();
				if (inside(mx, my, card.x() + 8.0f, card.y() + 6.0f, 34.0f, 34.0f)) {
					if (!this.favorites.remove(e.name())) {
						this.favorites.add(e.name());
					}
					return true;
				}
				if (inside(mx, my, card.x(), card.y(), CARD_W, CARD_H)) {
					toggleEntry(e);
					this.searchFocused = false;
					return true;
				}
			}
		}
		this.searchFocused = false;
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (this.section != Section.MODULES) {
			return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
		}
		Transform t = computeTransform();
		double mx = toDesignX(mouseX, t);
		double my = toDesignY(mouseY, t);
		if (inside(mx, my, CONTENT_X, GRID_Y0, CONTENT_W, GRID_BOTTOM - GRID_Y0)) {
			this.scrollTarget = clampScroll(this.scrollTarget - (float) (scrollY * 42.0));
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
			FableClient.drainOpenKey();
			this.onClose();
			return true;
		}
		boolean ctrl = (event.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0;
		if (ctrl && key == GLFW.GLFW_KEY_K) {
			this.searchFocused = true;
			return true;
		}
		if (this.searchFocused) {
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
			if (key == GLFW.GLFW_KEY_ESCAPE) {
				this.searchFocused = false;
				return true;
			}
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (!this.searchFocused) {
			return super.charTyped(event);
		}
		int cp = event.codepoint();
		if (cp >= 32 && cp != 127 && this.query.length() < 48) {
			StringBuilder sb = new StringBuilder(this.query);
			sb.appendCodePoint(cp);
			this.query = sb.toString();
		}
		return true;
	}

	// ------------------------------------------------------------ NanoVG drawing

	public void drawNano() {
		Transform t = computeTransform();
		NanoUi ui = NanoUi.get();
		if (!ui.beginFrame(t.logicalW, t.logicalH, t.pixelRatio, t.fbW, t.fbH)) {
			return;
		}
		try {
			ui.rect(0.0f, 0.0f, t.logicalW, t.logicalH, COLOR_DIM);

			long now = System.nanoTime();
			float dt = this.lastNano == 0L ? 0.016f : Math.min((now - this.lastNano) / 1_000_000_000.0f, 0.1f);
			this.lastNano = now;
			this.scrollCurrent += (this.scrollTarget - this.scrollCurrent) * Math.min(1.0f, dt * 14.0f);
			if (Math.abs(this.scrollTarget - this.scrollCurrent) < 0.05f) {
				this.scrollCurrent = this.scrollTarget;
			}
			this.mouseX = (float) toDesignX(this.lastMouseGuiX, t);
			this.mouseY = (float) toDesignY(this.lastMouseGuiY, t);

			ui.save();
			ui.translate(t.offX, t.offY);
			ui.scale(t.scale, t.scale);
			float openT = Math.min(1.0f, (now - this.openedAt) / 180_000_000.0f);
			if (openT < 1.0f) {
				ui.globalAlpha(Math.max(0.0f, openT));
			}
			drawPanel(ui);
			ui.restore();
		} finally {
			ui.endFrame();
		}
	}

	private void drawPanel(NanoUi ui) {
		// Panel + sidebar.
		ui.roundedRect(0.0f, 0.0f, DW, DH, RADIUS, COLOR_PANEL);
		ui.save();
		ui.scissor(0.0f, 0.0f, SIDEBAR_W, DH);
		ui.roundedRect(0.0f, 0.0f, SIDEBAR_W + RADIUS, DH, RADIUS, COLOR_SIDEBAR);
		ui.restore();
		ui.roundedRectOutline(0.0f, 0.0f, DW, DH, RADIUS, 1.0f, COLOR_BORDER);
		ui.line(SIDEBAR_W, 12.0f, SIDEBAR_W, DH - 12.0f, 1.0f, COLOR_BORDER);

		drawSidebar(ui);
		drawHeader(ui);

		if (this.section == Section.MODULES) {
			drawTabs(ui);
			drawGrid(ui);
		} else {
			drawSectionEmptyState(ui);
		}
	}

	private void drawSidebar(NanoUi ui) {
		ui.textMid(NanoUi.FONT_SEMIBOLD, 27.0f, 22.0f, 44.0f, "FABLE", COLOR_SALMON, NanoUi.ALIGN_LEFT);

		// Search box (shared query with the header filter).
		float[] sr = sidebarSearchRect();
		boolean hoverSearch = inside(this.mouseX, this.mouseY, sr);
		ui.roundedRect(sr[0], sr[1], sr[2], sr[3], 9.0f, hoverSearch || this.searchFocused ? 0xFF313243 : COLOR_INPUT);
		ui.roundedRectOutline(sr[0], sr[1], sr[2], sr[3], 9.0f, 1.0f,
			this.searchFocused ? COLOR_SALMON : COLOR_BORDER);
		drawMagnifier(ui, sr[0] + 20.0f, sr[1] + sr[3] / 2.0f, 17.0f, COLOR_MUTED);
		float textX = sr[0] + 38.0f;
		float textW = sr[2] - 38.0f - 62.0f;
		ui.save();
		ui.scissor(textX, sr[1], Math.max(0.0f, textW), sr[3]);
		if (this.query.isEmpty()) {
			ui.textMid(NanoUi.FONT_REGULAR, 15.0f, textX, sr[1] + sr[3] / 2.0f, "Search", COLOR_FAINT, NanoUi.ALIGN_LEFT);
		} else {
			ui.textMid(NanoUi.FONT_REGULAR, 15.0f, textX, sr[1] + sr[3] / 2.0f, this.query, COLOR_TEXT, NanoUi.ALIGN_LEFT);
			if (this.searchFocused) {
				drawCaret(ui, textX + ui.textWidth(NanoUi.FONT_REGULAR, 15.0f, this.query) + 2.0f, sr[1] + sr[3] / 2.0f);
			}
		}
		ui.restore();
		drawChip(ui, sr[0] + sr[2] - 56.0f, sr[1] + 10.0f, 32.0f, "Ctrl");
		drawChip(ui, sr[0] + sr[2] - 20.0f, sr[1] + 10.0f, 16.0f, "K");

		ui.textLeft(NanoUi.FONT_MEDIUM, 12.0f, 22.0f, 142.0f, "MODS & OPTIONS", COLOR_FAINT);
		for (Section s : MAIN_NAV) {
			drawNavItem(ui, s);
		}
		ui.textLeft(NanoUi.FONT_MEDIUM, 12.0f, 22.0f, 422.0f, "CLIENT", COLOR_FAINT);
		drawNavItem(ui, Section.GENERAL);
		drawNavItem(ui, Section.EDIT_HUD);

		drawUserCard(ui);
	}

	private void drawNavItem(NanoUi ui, Section s) {
		float[] r = navRect(s);
		boolean active = this.section == s;
		boolean hover = inside(this.mouseX, this.mouseY, r);
		if (active) {
			ui.roundedRect(r[0], r[1], r[2], r[3], 10.0f, COLOR_SALMON);
		} else if (hover) {
			ui.roundedRect(r[0], r[1], r[2], r[3], 10.0f, 0xFF2E303F);
		}
		int color = active ? COLOR_SALMON_TEXT : (hover ? COLOR_TEXT : COLOR_MUTED);
		int iconColor = active ? COLOR_SALMON_TEXT : COLOR_FAINT;
		// Edit HUD carries its key hint chip instead of plain label+icon overhang.
		drawNavIcon(ui, s, r[0] + 26.0f, r[1] + r[3] / 2.0f, iconColor);
		ui.textMid(NanoUi.FONT_MEDIUM, 17.0f, r[0] + 50.0f, r[1] + r[3] / 2.0f + 1.0f, s.title, color, NanoUi.ALIGN_LEFT);
		if (s == Section.EDIT_HUD) {
			float chipW = 76.0f;
			float chipX = r[0] + r[2] - chipW - 10.0f;
			ui.roundedRect(chipX, r[1] + 11.0f, chipW, 20.0f, 6.0f, active ? 0xFFD97768 : COLOR_CHIP);
			ui.textMid(NanoUi.FONT_MEDIUM, 11.0f, chipX + chipW / 2.0f, r[1] + 21.0f,
				"Right Shift", active ? COLOR_SALMON_TEXT : COLOR_MUTED, NanoUi.ALIGN_CENTER);
		}
	}

	private void drawChip(NanoUi ui, float x, float y, float w, String label) {
		ui.roundedRect(x, y, w, 18.0f, 5.0f, COLOR_CHIP);
		ui.textMid(NanoUi.FONT_MEDIUM, 10.0f, x + w / 2.0f, y + 9.0f, label, COLOR_MUTED, NanoUi.ALIGN_CENTER);
	}

	private void drawUserCard(NanoUi ui) {
		float x = 14.0f;
		float y = DH - 82.0f;
		float w = SIDEBAR_W - 28.0f;
		float h = 60.0f;
		ui.roundedRect(x, y, w, h, 10.0f, 0xFF23242F);
		// Avatar tile with a little pixel glyph.
		ui.roundedRect(x + 10.0f, y + 12.0f, 36.0f, 36.0f, 8.0f, 0xFF14151C);
		int g = 0xFFE8E9EE;
		ui.rect(x + 18.0f, y + 22.0f, 7.0f, 7.0f, g);
		ui.rect(x + 27.0f, y + 22.0f, 5.0f, 5.0f, g);
		ui.rect(x + 22.0f, y + 31.0f, 9.0f, 5.0f, g);
		ui.rect(x + 18.0f, y + 29.0f, 4.0f, 7.0f, g);

		String username = "Player";
		try {
			String n = Minecraft.getInstance().getUser().getName();
			if (n != null && !n.isEmpty()) {
				username = n;
			}
		} catch (Throwable ignored) {
			// fall back to the placeholder name
		}
		ui.textLeft(NanoUi.FONT_MEDIUM, 15.0f, x + 56.0f, y + 16.0f, username, COLOR_TEXT);
		ui.textLeft(NanoUi.FONT_REGULAR, 12.0f, x + 56.0f, y + 34.0f, "Fabric · 1.21.11", COLOR_FAINT);
		// Status glyphs (info / bell), decorative like the reference.
		ui.circleOutline(x + w - 52.0f, y + 30.0f, 8.0f, 1.6f, COLOR_FAINT);
		ui.textMid(NanoUi.FONT_SEMIBOLD, 11.0f, x + w - 52.0f, y + 31.0f, "i", COLOR_FAINT, NanoUi.ALIGN_CENTER);
	}

	private void drawHeader(NanoUi ui) {
		boolean canBack = !this.backStack.isEmpty();
		boolean canFwd = !this.forwardStack.isEmpty();
		float[] back = backRect();
		float[] fwd = forwardRect();
		if (inside(this.mouseX, this.mouseY, back)) {
			ui.roundedRect(back[0], back[1], back[2], back[3], 8.0f, 0xFF313243);
		}
		if (inside(this.mouseX, this.mouseY, fwd)) {
			ui.roundedRect(fwd[0], fwd[1], fwd[2], fwd[3], 8.0f, 0xFF313243);
		}
		int backColor = canBack ? COLOR_TEXT : COLOR_DISABLED;
		int fwdColor = canFwd ? COLOR_TEXT : COLOR_DISABLED;
		ui.polyline(new float[]{back[0] + 18.0f, back[1] + 8.0f, back[0] + 10.0f, back[1] + 14.0f,
			back[0] + 18.0f, back[1] + 20.0f}, false, 2.0f, backColor);
		ui.polyline(new float[]{fwd[0] + 10.0f, fwd[1] + 8.0f, fwd[0] + 18.0f, fwd[1] + 14.0f,
			fwd[0] + 10.0f, fwd[1] + 20.0f}, false, 2.0f, fwdColor);

		ui.textMid(NanoUi.FONT_SEMIBOLD, 27.0f, CONTENT_X + 84.0f, 42.0f, this.section.title, COLOR_TEXT, NanoUi.ALIGN_LEFT);

		// Close.
		float[] close = closeRect();
		boolean hoverClose = inside(this.mouseX, this.mouseY, close);
		if (hoverClose) {
			ui.roundedRect(close[0], close[1], close[2], close[3], 8.0f, 0xFF313243);
		}
		int closeColor = hoverClose ? COLOR_SALMON : COLOR_MUTED;
		ui.line(close[0] + 11.0f, close[1] + 11.0f, close[0] + 25.0f, close[1] + 25.0f, 2.0f, closeColor);
		ui.line(close[0] + 25.0f, close[1] + 11.0f, close[0] + 11.0f, close[1] + 25.0f, 2.0f, closeColor);

		if (this.section != Section.MODULES) {
			return;
		}

		// Sort dropdown.
		float[] sort = sortRect();
		boolean hoverSort = inside(this.mouseX, this.mouseY, sort);
		ui.roundedRect(sort[0], sort[1], sort[2], sort[3], 10.0f, hoverSort ? 0xFF404254 : 0xFF343645);
		float sortIconX = sort[0] + 22.0f;
		float cy = sort[1] + sort[3] / 2.0f;
		ui.line(sortIconX, cy - 9.0f, sortIconX, cy + 9.0f, 1.8f, COLOR_MUTED);
		ui.polyline(new float[]{sortIconX - 4.0f, cy - 5.0f, sortIconX, cy - 10.0f,
			sortIconX + 4.0f, cy - 5.0f}, false, 1.8f, COLOR_MUTED);
		ui.line(sortIconX + 10.0f, cy - 9.0f, sortIconX + 10.0f, cy + 9.0f, 1.8f, COLOR_MUTED);
		ui.polyline(new float[]{sortIconX + 6.0f, cy + 5.0f, sortIconX + 10.0f, cy + 10.0f,
			sortIconX + 14.0f, cy + 5.0f}, false, 1.8f, COLOR_MUTED);
		ui.textMid(NanoUi.FONT_REGULAR, 15.0f, sortIconX + 24.0f, cy + 1.0f, this.sortMode.label, COLOR_TEXT, NanoUi.ALIGN_LEFT);
		ui.polyline(new float[]{sort[0] + sort[2] - 24.0f, cy - 4.0f, sort[0] + sort[2] - 18.0f, cy + 3.0f,
			sort[0] + sort[2] - 12.0f, cy - 4.0f}, false, 1.8f, COLOR_MUTED);

		// Filter input.
		float[] filter = filterRect();
		boolean hoverFilter = inside(this.mouseX, this.mouseY, filter);
		ui.roundedRect(filter[0], filter[1], filter[2], filter[3], 10.0f,
			hoverFilter || this.searchFocused ? 0xFF313243 : COLOR_INPUT);
		ui.roundedRectOutline(filter[0], filter[1], filter[2], filter[3], 10.0f, 1.5f,
			this.searchFocused ? COLOR_SALMON : COLOR_BORDER);
		drawFunnel(ui, filter[0] + 20.0f, filter[1] + filter[3] / 2.0f, COLOR_MUTED);
		float textX = filter[0] + 40.0f;
		ui.save();
		ui.scissor(textX, filter[1] + 2.0f, filter[2] - 48.0f, filter[3] - 4.0f);
		if (this.query.isEmpty()) {
			ui.textMid(NanoUi.FONT_REGULAR, 15.0f, textX, filter[1] + filter[3] / 2.0f + 1.0f,
				"Filter mods", COLOR_FAINT, NanoUi.ALIGN_LEFT);
		} else {
			ui.textMid(NanoUi.FONT_REGULAR, 15.0f, textX, filter[1] + filter[3] / 2.0f + 1.0f,
				this.query, COLOR_TEXT, NanoUi.ALIGN_LEFT);
			if (this.searchFocused) {
				drawCaret(ui, textX + ui.textWidth(NanoUi.FONT_REGULAR, 15.0f, this.query) + 2.0f,
					filter[1] + filter[3] / 2.0f);
			}
		}
		ui.restore();
	}

	private void drawCaret(NanoUi ui, float x, float cy) {
		if ((System.currentTimeMillis() / 530L) % 2L == 0L) {
			ui.line(x, cy - 8.0f, x, cy + 8.0f, 1.6f, COLOR_TEXT);
		}
	}

	private void drawTabs(NanoUi ui) {
		for (TabRect tab : tabRects()) {
			boolean active = this.category == tab.category();
			boolean hover = inside(this.mouseX, this.mouseY, tab.x(), TAB_Y, tab.w(), 26.0f);
			int labelColor = active ? COLOR_TEXT : (hover ? 0xFFD0D3DE : COLOR_MUTED);
			float cy = TAB_Y + 13.0f;
			ui.textMid(NanoUi.FONT_MEDIUM, 16.0f, tab.x(), cy, tab.category().title, labelColor, NanoUi.ALIGN_LEFT);
			float labelW = ui.textWidth(NanoUi.FONT_MEDIUM, 16.0f, tab.category().title);
			String count = Integer.toString(tab.count());
			ui.textMid(NanoUi.FONT_REGULAR, 13.0f, tab.x() + labelW + 6.0f, cy + 1.0f, count, COLOR_FAINT, NanoUi.ALIGN_LEFT);
			if (active) {
				float countW = ui.textWidth(NanoUi.FONT_REGULAR, 13.0f, count);
				ui.roundedRect(tab.x(), TAB_Y + 24.0f, labelW + 6.0f + countW, 3.0f, 1.5f, COLOR_SALMON);
			}
		}
	}

	private void drawGrid(NanoUi ui) {
		this.scrollTarget = clampScroll(this.scrollTarget);
		List<Entry> entries = filteredEntries();
		float viewportH = GRID_BOTTOM - GRID_Y0;

		ui.save();
		ui.scissor(CONTENT_X - 4.0f, GRID_Y0 - 4.0f, CONTENT_W + 8.0f, viewportH + 8.0f);
		for (CardRect card : cardRects(entries)) {
			drawCard(ui, card);
		}
		ui.restore();

		if (entries.isEmpty()) {
			drawGridEmptyState(ui);
		} else if (maxScroll(entries) > 0.0f) {
			float totalH = contentHeight(entries);
			float thumbH = Math.max(36.0f, viewportH * viewportH / totalH);
			float max = maxScroll(entries);
			float thumbY = GRID_Y0 + (this.scrollCurrent / max) * (viewportH - thumbH);
			float trackX = CONTENT_RIGHT + 8.0f;
			ui.roundedRect(trackX, GRID_Y0, 5.0f, viewportH, 2.5f, 0xFF2E2F3B);
			ui.roundedRect(trackX, thumbY, 5.0f, thumbH, 2.5f, 0xFF55586B);
		}
	}

	private void drawCard(NanoUi ui, CardRect card) {
		if (card.y() + CARD_H < GRID_Y0 - 8.0f || card.y() > GRID_BOTTOM + 8.0f) {
			return;
		}
		Entry e = card.entry();
		float x = card.x();
		float y = card.y();
		boolean enabled = this.enabled.contains(e.name());
		boolean hover = inside(this.mouseX, this.mouseY, x, y, CARD_W, CARD_H);

		ui.roundedRect(x, y, CARD_W, CARD_H, 14.0f, hover ? COLOR_CARD_HOVER : COLOR_CARD);
		if (hover) {
			ui.roundedRectOutline(x, y, CARD_W, CARD_H, 14.0f, 1.0f, 0xFF55586B);
		}

		// Name strip with the card's bottom corners rounded.
		ui.roundedBottomRect(x, y + CARD_H - STRIP_H, CARD_W, STRIP_H, 14.0f,
			enabled ? COLOR_SALMON : COLOR_STRIP_OFF);
		ui.textMid(NanoUi.FONT_MEDIUM, 16.0f, x + CARD_W / 2.0f, y + CARD_H - STRIP_H / 2.0f + 1.0f,
			e.name(), enabled ? COLOR_SALMON_TEXT : 0xFFC6C9D4, NanoUi.ALIGN_CENTER);

		// Centre icon.
		drawIcon(ui, e.icon(), x + CARD_W / 2.0f, y + (CARD_H - STRIP_H) / 2.0f + 4.0f, 46.0f, COLOR_ICON);

		// Favourite star (top-left; the hit area is larger than the glyph).
		drawStar(ui, x + 24.0f, y + 22.0f, 9.0f, this.favorites.contains(e.name()));

		// Hover affordance dot.
		if (hover) {
			ui.circle(x + CARD_W - 17.0f, y + 17.0f, 4.5f, COLOR_SALMON);
		}
	}

	private void drawStar(NanoUi ui, float cx, float cy, float r, boolean filled) {
		float[] pts = new float[10];
		for (int i = 0; i < 10; i++) {
			double a = -Math.PI / 2.0 + i * Math.PI / 5.0;
			float rad = (i % 2 == 0) ? r : r * 0.45f;
			pts[i * 2] = cx + (float) Math.cos(a) * rad;
			pts[i * 2 + 1] = cy + (float) Math.sin(a) * rad;
		}
		if (filled) {
			ui.polygon(pts, COLOR_FAV);
		} else {
			ui.polyline(pts, true, 1.6f, 0xFF9AA0AE);
		}
	}

	private void drawGridEmptyState(NanoUi ui) {
		float cx = CONTENT_X + CONTENT_W / 2.0f;
		float cy = GRID_Y0 + (GRID_BOTTOM - GRID_Y0) / 2.0f;
		String heading;
		String line;
		if (!this.query.isEmpty()) {
			heading = "No matches for \"" + this.query + "\"";
			line = "Try a different filter.";
		} else if (this.category == Category.FAVORITES) {
			heading = "No favorites yet";
			line = "Star a module card to pin it here.";
		} else {
			heading = "Nothing here yet";
			line = "Pick another category tab.";
		}
		ui.textMid(NanoUi.FONT_SEMIBOLD, 22.0f, cx, cy - 12.0f, heading, COLOR_TEXT, NanoUi.ALIGN_CENTER);
		ui.textMid(NanoUi.FONT_REGULAR, 15.0f, cx, cy + 14.0f, line, COLOR_MUTED, NanoUi.ALIGN_CENTER);
	}

	private void drawSectionEmptyState(NanoUi ui) {
		float x = CONTENT_X;
		float y = GRID_Y0;
		float w = CONTENT_W;
		float h = GRID_BOTTOM - GRID_Y0;
		ui.roundedRect(x, y, w, h, 14.0f, COLOR_CARD);
		ui.roundedRectOutline(x, y, w, h, 14.0f, 1.0f, COLOR_BORDER);

		String heading;
		String[] lines;
		switch (this.section) {
			case PROFILES -> {
				heading = "No profiles yet";
				lines = new String[]{
					"Profiles save module states, binds and HUD layout.",
					"They live in config/fable/profiles/ and land with the module system."
				};
			}
			case FRIENDS -> {
				heading = "No friends yet";
				lines = new String[]{
					"Friends get their own colour in ESP and a HUD list.",
					"Stored in config/fable/friends.json."
				};
			}
			case KEYBINDS -> {
				heading = "Keybinds";
				lines = new String[]{
					"Open Fable GUI \u2014 Right Shift (rebindable in Options > Controls > Fable)",
					"Module binds appear here as modules land."
				};
			}
			case WAYPOINTS -> {
				heading = "No waypoints yet";
				lines = new String[]{
					"Waypoints \u2014 coords, bases, death locations \u2014 land with World modules."
				};
			}
			case GENERAL -> {
				heading = "General";
				lines = new String[]{
					"Fable 0.3.1 \u2014 Minecraft 1.21.11 \u00B7 Fabric Loader \u00B7 bundled Fabric API",
					"NanoVG renderer with bundled Inter font (SIL OFL, assets/fable/fonts/).",
					"Accent colour and GUI scale settings land with modules."
				};
			}
			case EDIT_HUD -> {
				heading = "Edit HUD";
				lines = new String[]{
					"Drag-to-place HUD elements arrive with the HUD modules.",
					"Right Shift or Esc closes this screen."
				};
			}
			default -> {
				heading = this.section.title;
				lines = new String[0];
			}
		}

		float cx = x + w / 2.0f;
		ui.rect(cx - 6.0f, y + 34.0f, 12.0f, 12.0f, COLOR_SALMON);
		float textY = y + 76.0f;
		ui.textMid(NanoUi.FONT_SEMIBOLD, 24.0f, cx, textY, heading, COLOR_TEXT, NanoUi.ALIGN_CENTER);
		textY += 34.0f;
		for (String line : lines) {
			ui.textMid(NanoUi.FONT_REGULAR, 16.0f, cx, textY, line, COLOR_MUTED, NanoUi.ALIGN_CENTER);
			textY += 24.0f;
		}
	}

	// ------------------------------------------------------------ icons (vector paths)

	private void drawIcon(NanoUi ui, String icon, float cx, float cy, float size, int color) {
		float u = size / 46.0f;
		float w = 2.4f * u;
		switch (icon) {
			case "eye" -> {
				ui.ellipseOutline(cx, cy, 20.0f * u, 13.0f * u, w, color);
				ui.circle(cx, cy, 5.5f * u, color);
			}
			case "pin" -> {
				ui.circleOutline(cx, cy - 6.0f * u, 10.0f * u, w, color);
				ui.polyline(new float[]{cx - 9.0f * u, cy - 1.0f * u, cx, cy + 18.0f * u,
					cx + 9.0f * u, cy - 1.0f * u}, false, w, color);
				ui.circle(cx, cy - 6.0f * u, 3.0f * u, color);
			}
			case "cube" -> {
				ui.polyline(new float[]{cx, cy - 18.0f * u, cx + 16.0f * u, cy - 9.0f * u,
					cx + 16.0f * u, cy + 9.0f * u, cx, cy + 18.0f * u,
					cx - 16.0f * u, cy + 9.0f * u, cx - 16.0f * u, cy - 9.0f * u}, true, w, color);
				ui.line(cx, cy - 18.0f * u, cx, cy - 2.0f * u, w, color);
				ui.line(cx, cy - 2.0f * u, cx - 16.0f * u, cy - 9.0f * u, w, color);
				ui.line(cx, cy - 2.0f * u, cx + 16.0f * u, cy - 9.0f * u, w, color);
			}
			case "camera" -> {
				ui.roundedRectOutline(cx - 17.0f * u, cy - 11.0f * u, 24.0f * u, 22.0f * u, 4.0f * u, w, color);
				ui.polyline(new float[]{cx + 7.0f * u, cy - 4.0f * u, cx + 18.0f * u, cy - 10.0f * u,
					cx + 18.0f * u, cy + 10.0f * u, cx + 7.0f * u, cy + 4.0f * u}, true, w, color);
			}
			case "zoom" -> {
				ui.circleOutline(cx - 4.0f * u, cy - 4.0f * u, 13.0f * u, w, color);
				ui.line(cx + 5.0f * u, cy + 5.0f * u, cx + 16.0f * u, cy + 16.0f * u, w * 1.4f, color);
				ui.line(cx - 9.0f * u, cy - 4.0f * u, cx + 1.0f * u, cy - 4.0f * u, w, color);
				ui.line(cx - 4.0f * u, cy - 9.0f * u, cx - 4.0f * u, cy + 1.0f * u, w, color);
			}
			case "noRender" -> {
				ui.circleOutline(cx, cy, 16.0f * u, w, color);
				ui.line(cx - 11.0f * u, cy + 11.0f * u, cx + 11.0f * u, cy - 11.0f * u, w, color);
			}
			case "totem" -> {
				ui.roundedRectOutline(cx - 6.0f * u, cy - 18.0f * u, 12.0f * u, 12.0f * u, 3.0f * u, w, color);
				ui.roundedRectOutline(cx - 9.0f * u, cy - 6.0f * u, 18.0f * u, 24.0f * u, 4.0f * u, w, color);
				ui.line(cx - 9.0f * u, cy + 1.0f * u, cx - 17.0f * u, cy - 4.0f * u, w, color);
				ui.line(cx + 9.0f * u, cy + 1.0f * u, cx + 17.0f * u, cy - 4.0f * u, w, color);
				ui.line(cx - 13.0f * u, cy + 18.0f * u, cx + 13.0f * u, cy + 18.0f * u, w, color);
			}
			case "list" -> {
				for (int i = -1; i <= 1; i++) {
					float ly = cy + i * 11.0f * u;
					ui.circle(cx - 14.0f * u, ly, 2.2f * u, color);
					ui.line(cx - 7.0f * u, ly, cx + 16.0f * u, ly, w, color);
				}
			}
			case "chevrons" -> {
				ui.polyline(new float[]{cx - 15.0f * u, cy - 12.0f * u, cx - 3.0f * u, cy,
					cx - 15.0f * u, cy + 12.0f * u}, false, w, color);
				ui.polyline(new float[]{cx - 3.0f * u, cy - 12.0f * u, cx + 9.0f * u, cy,
					cx - 3.0f * u, cy + 12.0f * u}, false, w, color);
			}
			case "noFall" -> {
				ui.line(cx, cy - 16.0f * u, cx, cy + 8.0f * u, w * 1.3f, color);
				ui.polyline(new float[]{cx - 9.0f * u, cy, cx, cy + 10.0f * u,
					cx + 9.0f * u, cy}, false, w, color);
				ui.line(cx - 16.0f * u, cy + 17.0f * u, cx + 16.0f * u, cy + 17.0f * u, w, color);
			}
			case "crosshair" -> {
				ui.line(cx - 17.0f * u, cy - 17.0f * u, cx - 7.0f * u, cy - 17.0f * u, w, color);
				ui.line(cx - 17.0f * u, cy - 17.0f * u, cx - 17.0f * u, cy - 7.0f * u, w, color);
				ui.line(cx + 17.0f * u, cy - 17.0f * u, cx + 7.0f * u, cy - 17.0f * u, w, color);
				ui.line(cx + 17.0f * u, cy - 17.0f * u, cx + 17.0f * u, cy - 7.0f * u, w, color);
				ui.line(cx - 17.0f * u, cy + 17.0f * u, cx - 7.0f * u, cy + 17.0f * u, w, color);
				ui.line(cx - 17.0f * u, cy + 17.0f * u, cx - 17.0f * u, cy + 7.0f * u, w, color);
				ui.line(cx + 17.0f * u, cy + 17.0f * u, cx + 7.0f * u, cy + 17.0f * u, w, color);
				ui.line(cx + 17.0f * u, cy + 17.0f * u, cx + 17.0f * u, cy + 7.0f * u, w, color);
				ui.circle(cx, cy, 3.0f * u, color);
			}
			case "apple" -> {
				ui.circleOutline(cx, cy + 4.0f * u, 13.0f * u, w, color);
				ui.line(cx, cy - 9.0f * u, cx + 3.0f * u, cy - 17.0f * u, w, color);
				ui.ellipseOutline(cx + 9.0f * u, cy - 14.0f * u, 6.0f * u, 3.5f * u, w, color);
			}
			case "hammer" -> {
				ui.line(cx - 12.0f * u, cy + 16.0f * u, cx + 3.0f * u, cy - 3.0f * u, w * 1.5f, color);
				ui.roundedRectOutline(cx - 3.0f * u, cy - 18.0f * u, 20.0f * u, 13.0f * u, 3.0f * u, w, color);
			}
			case "refill" -> {
				ui.arc(cx, cy, 13.0f * u, -0.6f, 4.0f, w, color);
				ui.polyline(new float[]{cx + 5.0f * u, cy - 9.0f * u, cx + 14.0f * u, cy - 2.0f * u,
					cx + 6.0f * u, cy + 3.0f * u}, false, w, color);
			}
			case "clock" -> {
				ui.circleOutline(cx, cy, 16.0f * u, w, color);
				ui.line(cx, cy, cx, cy - 10.0f * u, w, color);
				ui.line(cx, cy, cx + 7.0f * u, cy + 4.0f * u, w, color);
			}
			case "coords" -> {
				ui.line(cx - 17.0f * u, cy - 10.0f * u, cx - 17.0f * u, cy - 17.0f * u, w, color);
				ui.line(cx - 17.0f * u, cy - 17.0f * u, cx - 10.0f * u, cy - 17.0f * u, w, color);
				ui.line(cx + 17.0f * u, cy - 10.0f * u, cx + 17.0f * u, cy - 17.0f * u, w, color);
				ui.line(cx + 17.0f * u, cy - 17.0f * u, cx + 10.0f * u, cy - 17.0f * u, w, color);
				ui.line(cx - 17.0f * u, cy + 10.0f * u, cx - 17.0f * u, cy + 17.0f * u, w, color);
				ui.line(cx - 17.0f * u, cy + 17.0f * u, cx - 10.0f * u, cy + 17.0f * u, w, color);
				ui.line(cx + 17.0f * u, cy + 10.0f * u, cx + 17.0f * u, cy + 17.0f * u, w, color);
				ui.line(cx + 17.0f * u, cy + 17.0f * u, cx + 10.0f * u, cy + 17.0f * u, w, color);
				ui.circle(cx, cy, 2.6f * u, color);
			}
			case "pulse" -> ui.polyline(new float[]{cx - 17.0f * u, cy, cx - 8.0f * u, cy,
				cx - 3.0f * u, cy - 11.0f * u, cx + 3.0f * u, cy + 9.0f * u,
				cx + 7.0f * u, cy, cx + 17.0f * u, cy}, false, w, color);
			case "armor" -> ui.polyline(new float[]{cx - 13.0f * u, cy - 14.0f * u,
				cx - 5.0f * u, cy - 10.0f * u, cx + 5.0f * u, cy - 10.0f * u,
				cx + 13.0f * u, cy - 14.0f * u, cx + 11.0f * u, cy + 16.0f * u,
				cx - 11.0f * u, cy + 16.0f * u}, true, w, color);
			case "potion" -> {
				ui.roundedRectOutline(cx - 9.0f * u, cy - 4.0f * u, 18.0f * u, 20.0f * u, 4.0f * u, w, color);
				ui.roundedRectOutline(cx - 4.0f * u, cy - 16.0f * u, 8.0f * u, 12.0f * u, 2.0f * u, w, color);
				ui.circle(cx - 3.0f * u, cy + 5.0f * u, 2.0f * u, color);
				ui.circle(cx + 4.0f * u, cy + 10.0f * u, 1.6f * u, color);
			}
			case "friends" -> {
				ui.circleOutline(cx - 8.0f * u, cy - 8.0f * u, 7.0f * u, w, color);
				ui.circleOutline(cx + 10.0f * u, cy - 6.0f * u, 6.0f * u, w, color);
				ui.polyline(new float[]{cx - 19.0f * u, cy + 14.0f * u, cx - 15.0f * u, cy + 4.0f * u,
					cx - 1.0f * u, cy + 4.0f * u, cx + 3.0f * u, cy + 14.0f * u}, false, w, color);
				ui.line(cx + 8.0f * u, cy + 14.0f * u, cx + 11.0f * u, cy + 5.0f * u, w, color);
				ui.line(cx + 11.0f * u, cy + 5.0f * u, cx + 17.0f * u, cy + 10.0f * u, w, color);
			}
			case "panic" -> {
				float[] pts = new float[16];
				for (int i = 0; i < 8; i++) {
					double a = Math.toRadians(22.5 + i * 45.0);
					pts[i * 2] = cx + (float) Math.cos(a) * 16.0f * u;
					pts[i * 2 + 1] = cy + (float) Math.sin(a) * 16.0f * u;
				}
				ui.polyline(pts, true, w, color);
				ui.line(cx, cy - 8.0f * u, cx, cy + 2.0f * u, w * 1.4f, color);
				ui.circle(cx, cy + 8.0f * u, 2.0f * u, color);
			}
			case "chat" -> {
				ui.roundedRectOutline(cx - 16.0f * u, cy - 12.0f * u, 32.0f * u, 22.0f * u, 5.0f * u, w, color);
				ui.polyline(new float[]{cx - 8.0f * u, cy + 10.0f * u, cx - 12.0f * u, cy + 18.0f * u,
					cx + 2.0f * u, cy + 10.0f * u}, false, w, color);
				ui.line(cx - 9.0f * u, cy - 4.0f * u, cx + 9.0f * u, cy - 4.0f * u, w, color);
				ui.line(cx - 9.0f * u, cy + 3.0f * u, cx + 4.0f * u, cy + 3.0f * u, w, color);
			}
			default -> ui.circleOutline(cx, cy, 14.0f * u, w, color);
		}
	}

	private void drawNavIcon(NanoUi ui, Section s, float cx, float cy, int color) {
		String key = switch (s) {
			case MODULES -> "sliders";
			case PROFILES -> "person";
			case FRIENDS -> "friends";
			case KEYBINDS -> "keyboard";
			case WAYPOINTS -> "pin";
			case GENERAL -> "gear";
			case EDIT_HUD -> "layout";
		};
		if (key.equals("sliders")) {
			float u = 22.0f / 46.0f;
			float w = 1.9f;
			for (int i = -1; i <= 1; i++) {
				float ly = cy + i * 12.0f * u;
				ui.line(cx - 16.0f * u, ly, cx + 16.0f * u, ly, w, color);
			}
			ui.circleOutline(cx - 6.0f * u, cy - 12.0f * u, 4.0f * u, w, color);
			ui.circleOutline(cx + 7.0f * u, cy, 4.0f * u, w, color);
			ui.circleOutline(cx - 2.0f * u, cy + 12.0f * u, 4.0f * u, w, color);
		} else if (key.equals("person")) {
			ui.circleOutline(cx, cy - 7.0f, 6.5f, 1.9f, color);
			ui.polyline(new float[]{cx - 12.0f, cy + 13.0f, cx - 8.0f, cy + 4.0f,
				cx + 8.0f, cy + 4.0f, cx + 12.0f, cy + 13.0f}, false, 1.9f, color);
		} else if (key.equals("keyboard")) {
			ui.roundedRectOutline(cx - 15.0f, cy - 9.0f, 30.0f, 18.0f, 4.0f, 1.9f, color);
			for (int r = -1; r <= 1; r++) {
				for (int c = -1; c <= 1; c++) {
					ui.circle(cx + c * 8.0f, cy + r * 5.0f, 1.4f, color);
				}
			}
		} else if (key.equals("gear")) {
			ui.circleOutline(cx, cy, 6.0f, 1.9f, color);
			for (int i = 0; i < 6; i++) {
				double a = i * Math.PI / 3.0;
				ui.line(cx + (float) Math.cos(a) * 8.5f, cy + (float) Math.sin(a) * 8.5f,
					cx + (float) Math.cos(a) * 12.5f, cy + (float) Math.sin(a) * 12.5f, 1.9f, color);
			}
		} else if (key.equals("layout")) {
			ui.roundedRectOutline(cx - 13.0f, cy - 12.0f, 11.0f, 11.0f, 2.0f, 1.9f, color);
			ui.roundedRectOutline(cx + 2.0f, cy - 12.0f, 11.0f, 11.0f, 2.0f, 1.9f, color);
			ui.roundedRectOutline(cx - 13.0f, cy + 1.0f, 11.0f, 11.0f, 2.0f, 1.9f, color);
			ui.roundedRectOutline(cx + 2.0f, cy + 1.0f, 11.0f, 11.0f, 2.0f, 1.9f, color);
		} else {
			drawIcon(ui, key, cx, cy, 24.0f, color);
		}
	}

	private void drawMagnifier(NanoUi ui, float cx, float cy, float size, int color) {
		float u = size / 46.0f;
		ui.circleOutline(cx - 4.0f * u, cy - 4.0f * u, 12.0f * u, 2.0f * u, color);
		ui.line(cx + 5.0f * u, cy + 5.0f * u, cx + 15.0f * u, cy + 15.0f * u, 2.2f * u, color);
	}

	private void drawFunnel(NanoUi ui, float cx, float cy, int color) {
		ui.polyline(new float[]{cx - 9.0f, cy - 7.0f, cx + 9.0f, cy - 7.0f,
			cx + 3.0f, cy + 1.0f, cx + 3.0f, cy + 8.0f, cx - 3.0f, cy + 8.0f,
			cx - 3.0f, cy + 1.0f}, true, 1.8f, color);
	}

	// ------------------------------------------------------------ layout / hit rects

	private record TabRect(Category category, float x, float w, int count) {
	}

	private float[] sidebarSearchRect() {
		return new float[]{22.0f, 78.0f, 224.0f, 38.0f};
	}

	private float[] navRect(Section s) {
		float x = 14.0f;
		float w = SIDEBAR_W - 28.0f;
		float h = 42.0f;
		float y = switch (s) {
			case MODULES -> 158.0f;
			case PROFILES -> 206.0f;
			case FRIENDS -> 254.0f;
			case KEYBINDS -> 302.0f;
			case WAYPOINTS -> 350.0f;
			case GENERAL -> 438.0f;
			case EDIT_HUD -> DH - 150.0f;
		};
		return new float[]{x, y, w, h};
	}

	private float[] backRect() {
		return new float[]{CONTENT_X, 26.0f, 28.0f, 28.0f};
	}

	private float[] forwardRect() {
		return new float[]{CONTENT_X + 36.0f, 26.0f, 28.0f, 28.0f};
	}

	private float[] closeRect() {
		return new float[]{DW - 64.0f, 24.0f, 36.0f, 36.0f};
	}

	private float[] sortRect() {
		return new float[]{DW - 64.0f - 14.0f - 236.0f, HEADER_Y, 236.0f, 40.0f};
	}

	private float[] filterRect() {
		return new float[]{DW - 64.0f - 14.0f - 236.0f - 14.0f - 300.0f, HEADER_Y, 300.0f, 40.0f};
	}

	private List<TabRect> tabRects() {
		NanoUi ui = NanoUi.get();
		List<TabRect> out = new ArrayList<>();
		float x = CONTENT_X;
		for (Category c : Category.values()) {
			float labelW = ui.textWidth(NanoUi.FONT_MEDIUM, 16.0f, c.title);
			String count = Integer.toString(countFor(c));
			float countW = ui.textWidth(NanoUi.FONT_REGULAR, 13.0f, count);
			float w = labelW + 6.0f + countW;
			out.add(new TabRect(c, x, w, countFor(c)));
			x += w + 26.0f;
		}
		return out;
	}

	private int countFor(Category c) {
		return switch (c) {
			case ALL -> CATALOG.size();
			case FAVORITES -> this.favorites.size();
			default -> {
				int n = 0;
				for (Entry e : CATALOG) {
					if (e.category() == c) {
						n++;
					}
				}
				yield n;
			}
		};
	}

	private List<Entry> filteredEntries() {
		String q = this.query.toLowerCase(Locale.ROOT);
		List<Entry> out = new ArrayList<>();
		for (Entry e : CATALOG) {
			boolean categoryOk = switch (this.category) {
				case ALL -> true;
				case FAVORITES -> this.favorites.contains(e.name());
				default -> e.category() == this.category;
			};
			boolean queryOk = q.isEmpty()
				|| e.name().toLowerCase(Locale.ROOT).contains(q)
				|| e.category().name().toLowerCase(Locale.ROOT).contains(q);
			if (categoryOk && queryOk) {
				out.add(e);
			}
		}
		switch (this.sortMode) {
			case NAME -> out.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
			case RECENT -> out.sort((a, b) -> {
				int ia = this.recent.indexOf(a.name());
				int ib = this.recent.indexOf(b.name());
				if (ia < 0) {
					ia = Integer.MAX_VALUE;
				}
				if (ib < 0) {
					ib = Integer.MAX_VALUE;
				}
				return Integer.compare(ia, ib);
			});
			case RECOMMENDED -> {
				// catalog order
			}
		}
		return out;
	}

	private float contentHeight(List<Entry> entries) {
		int rows = (entries.size() + 3) / 4;
		return rows == 0 ? 0.0f : rows * (CARD_H + CARD_GAP) - CARD_GAP;
	}

	private float maxScroll(List<Entry> entries) {
		return Math.max(0.0f, contentHeight(entries) - (GRID_BOTTOM - GRID_Y0));
	}

	private float clampScroll(float v) {
		return Math.max(0.0f, Math.min(v, maxScroll(filteredEntries())));
	}

	private List<CardRect> cardRects() {
		return cardRects(filteredEntries());
	}

	private List<CardRect> cardRects(List<Entry> entries) {
		List<CardRect> out = new ArrayList<>();
		for (int i = 0; i < entries.size(); i++) {
			int col = i % 4;
			int row = i / 4;
			float x = CONTENT_X + col * (CARD_W + CARD_GAP);
			float y = GRID_Y0 + row * (CARD_H + CARD_GAP) - this.scrollCurrent;
			out.add(new CardRect(entries.get(i), x, y));
		}
		return out;
	}

	// ------------------------------------------------------------ state changes

	private void setSection(Section s) {
		if (s == this.section) {
			return;
		}
		this.backStack.push(this.section);
		this.forwardStack.clear();
		this.section = s;
		this.scrollTarget = 0.0f;
		this.scrollCurrent = 0.0f;
	}

	private void goBack() {
		if (this.backStack.isEmpty()) {
			return;
		}
		this.forwardStack.push(this.section);
		this.section = this.backStack.pop();
		this.scrollTarget = 0.0f;
		this.scrollCurrent = 0.0f;
	}

	private void goForward() {
		if (this.forwardStack.isEmpty()) {
			return;
		}
		this.backStack.push(this.section);
		this.section = this.forwardStack.pop();
		this.scrollTarget = 0.0f;
		this.scrollCurrent = 0.0f;
	}

	private void toggleEntry(Entry e) {
		if (!this.enabled.remove(e.name())) {
			this.enabled.add(e.name());
		}
		this.recent.remove(e.name());
		this.recent.add(0, e.name());
	}

	// ------------------------------------------------------------ GuiGraphics fallback
	// Simplified square-corner rendering in GUI-scaled coordinates, used only
	// when NanoVG cannot draw (see render()). Same design-space layout and
	// the same hit rects as the NanoVG path, so input behaviour is identical.

	private float fbX(float designX, Transform t) {
		return (designX * t.scale() + t.offX()) * ((float) t.guiW() / Math.max(1.0f, t.logicalW()));
	}

	private float fbY(float designY, Transform t) {
		return (designY * t.scale() + t.offY()) * ((float) t.guiH() / Math.max(1.0f, t.logicalH()));
	}

	private float fbW(float designW, Transform t) {
		return designW * t.scale() * ((float) t.guiW() / Math.max(1.0f, t.logicalW()));
	}

	private float fbH(float designH, Transform t) {
		return designH * t.scale() * ((float) t.guiH() / Math.max(1.0f, t.logicalH()));
	}

	private void fbRect(GuiGraphics g, Transform t, float dx, float dy, float dw, float dh, int color) {
		int x0 = (int) fbX(dx, t);
		int y0 = (int) fbY(dy, t);
		g.fill(x0, y0, x0 + Math.max(1, (int) fbW(dw, t)), y0 + Math.max(1, (int) fbH(dh, t)), color);
	}

	private void fbText(GuiGraphics g, Transform t, float dx, float dy, String s, int color) {
		g.drawString(this.font, s, (int) fbX(dx, t), (int) fbY(dy, t), color, false);
	}

	private void fbTextCentered(GuiGraphics g, Transform t, float dcx, float dy, String s, int color) {
		int w = this.font.width(s);
		int x = (int) (fbX(dcx, t) - w / 2.0f);
		g.drawString(this.font, s, x, (int) fbY(dy, t), color, false);
	}

	private void drawFallback(GuiGraphics g) {
		Transform t = computeTransform();
		g.fill(0, 0, this.width, this.height, COLOR_DIM);
		fbRect(g, t, 0.0f, 0.0f, DW, DH, COLOR_PANEL);
		fbRect(g, t, 0.0f, 0.0f, SIDEBAR_W, DH, COLOR_SIDEBAR);

		fbText(g, t, 22.0f, 34.0f, "FABLE", COLOR_SALMON);
		float[] sr = sidebarSearchRect();
		fbRect(g, t, sr[0], sr[1], sr[2], sr[3], COLOR_INPUT);
		fbText(g, t, sr[0] + 16.0f, sr[1] + 14.0f, this.query.isEmpty() ? "Search" : this.query,
			this.query.isEmpty() ? COLOR_FAINT : COLOR_TEXT);
		fbText(g, t, 22.0f, 140.0f, "MODS & OPTIONS", COLOR_FAINT);
		for (Section s : Section.values()) {
			float[] r = navRect(s);
			boolean active = this.section == s;
			if (active) {
				fbRect(g, t, r[0], r[1], r[2], r[3], COLOR_SALMON);
			}
			fbText(g, t, r[0] + 50.0f, r[1] + 16.0f, s.title, active ? COLOR_SALMON_TEXT : COLOR_MUTED);
		}
		fbText(g, t, 22.0f, 420.0f, "CLIENT", COLOR_FAINT);
		fbRect(g, t, 14.0f, DH - 82.0f, SIDEBAR_W - 28.0f, 60.0f, 0xFF23242F);
		fbText(g, t, 70.0f, DH - 66.0f, "Player", COLOR_TEXT);
		fbText(g, t, 70.0f, DH - 50.0f, "Fabric · 1.21.11", COLOR_FAINT);

		fbText(g, t, CONTENT_X + 84.0f, 32.0f, this.section.title, COLOR_TEXT);
		float[] close = closeRect();
		fbTextCentered(g, t, close[0] + close[2] / 2.0f, close[1] + 12.0f, "X", COLOR_MUTED);

		if (this.section != Section.MODULES) {
			String heading = this.section.title;
			float cx = CONTENT_X + CONTENT_W / 2.0f;
			fbTextCentered(g, t, cx, GRID_Y0 + 80.0f, heading, COLOR_TEXT);
			fbTextCentered(g, t, cx, GRID_Y0 + 100.0f,
				"Fallback renderer (NanoVG unavailable) — screen coming soon.", COLOR_MUTED);
			return;
		}

		float[] filter = filterRect();
		fbRect(g, t, filter[0], filter[1], filter[2], filter[3], COLOR_INPUT);
		fbText(g, t, filter[0] + 16.0f, filter[1] + 14.0f,
			this.query.isEmpty() ? "Filter mods" : this.query, this.query.isEmpty() ? COLOR_FAINT : COLOR_TEXT);
		float[] sort = sortRect();
		fbRect(g, t, sort[0], sort[1], sort[2], sort[3], 0xFF343645);
		fbText(g, t, sort[0] + 16.0f, sort[1] + 14.0f, this.sortMode.label, COLOR_TEXT);

		for (TabRect tab : tabRects()) {
			boolean active = this.category == tab.category();
			fbText(g, t, tab.x(), TAB_Y + 8.0f, tab.category().title + " " + tab.count(),
				active ? COLOR_TEXT : COLOR_MUTED);
			if (active) {
				fbRect(g, t, tab.x(), TAB_Y + 24.0f, tab.w(), 3.0f, COLOR_SALMON);
			}
		}

		List<Entry> entries = filteredEntries();
		if (entries.isEmpty()) {
			float cx = CONTENT_X + CONTENT_W / 2.0f;
			float cy = GRID_Y0 + (GRID_BOTTOM - GRID_Y0) / 2.0f;
			fbTextCentered(g, t, cx, cy - 10.0f, "No modules match", COLOR_TEXT);
			fbTextCentered(g, t, cx, cy + 6.0f, "Try a different filter or category.", COLOR_MUTED);
			return;
		}
		for (CardRect card : cardRects(entries)) {
			if (card.y() + CARD_H < GRID_Y0 || card.y() > GRID_BOTTOM) {
				continue;
			}
			Entry e = card.entry();
			boolean enabled = this.enabled.contains(e.name());
			fbRect(g, t, card.x(), card.y(), CARD_W, CARD_H, COLOR_CARD);
			fbRect(g, t, card.x(), card.y() + CARD_H - STRIP_H, CARD_W, STRIP_H,
				enabled ? COLOR_SALMON : COLOR_STRIP_OFF);
			fbTextCentered(g, t, card.x() + CARD_W / 2.0f, card.y() + CARD_H - STRIP_H + 18.0f,
				e.name(), enabled ? COLOR_SALMON_TEXT : 0xFFC6C9D4);
			fbTextCentered(g, t, card.x() + CARD_W / 2.0f, card.y() + (CARD_H - STRIP_H) / 2.0f - 5.0f,
				e.name().substring(0, 1), COLOR_FAINT);
			fbText(g, t, card.x() + 12.0f, card.y() + 10.0f, "*",
				this.favorites.contains(e.name()) ? COLOR_FAV : COLOR_FAINT);
		}
	}

	// ------------------------------------------------------------ transforms

	private Transform computeTransform() {
		Window window = Minecraft.getInstance().getWindow();
		int fbW = Math.max(1, window.getWidth());
		int fbH = Math.max(1, window.getHeight());
		int guiW = Math.max(1, window.getGuiScaledWidth());
		int guiH = Math.max(1, window.getGuiScaledHeight());
		float pixelRatio = fbH >= 1800 ? 2.0f : 1.0f;
		float logicalW = fbW / pixelRatio;
		float logicalH = fbH / pixelRatio;
		float scale = Math.min((logicalW - 24.0f) / DW, (logicalH - 24.0f) / DH);
		scale = Math.max(scale, 0.2f);
		return new Transform(logicalW, logicalH, pixelRatio, scale,
			(logicalW - DW * scale) / 2.0f, (logicalH - DH * scale) / 2.0f, fbW, fbH, guiW, guiH);
	}

	private double toDesignX(double guiX, Transform t) {
		double logicalX = (guiX * t.fbW() / t.guiW()) / t.pixelRatio();
		return (logicalX - t.offX()) / t.scale();
	}

	private double toDesignY(double guiY, Transform t) {
		double logicalY = (guiY * t.fbH() / t.guiH()) / t.pixelRatio();
		return (logicalY - t.offY()) / t.scale();
	}

	private static boolean inside(double mx, double my, float[] r) {
		return mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3];
	}

	private static boolean inside(double mx, double my, float x, float y, float w, float h) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
	}
}
