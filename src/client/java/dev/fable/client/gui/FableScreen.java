package dev.fable.client.gui;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Fable's Right Shift GUI (docs/DESIGN.md §3).
 *
 * <p>Shell first: sidebar navigation, category tabs, filter box and honest
 * empty states. Module cards and their detail panel pour in here once the
 * module system lands — nothing in this screen is a fake control. Layout
 * follows the reference screenshot (sidebar + header + tabs + content) with
 * Fable's own skin: neutral dark panels, one amber accent, no watermark.</p>
 *
 * <p>Interaction is deliberately all vanilla widgets (buttons, edit box) so
 * this shell compiles and behaves on 1.21.11 without custom mouse-event
 * plumbing; the static layout is hand-drawn with {@link GuiGraphics}.</p>
 */
public class FableScreen extends Screen {
	// Palette (docs/DESIGN.md §3). ARGB, as 1.21.6+ requires.
	private static final int COLOR_DIM = 0xB3000000;
	private static final int COLOR_PANEL = 0xFF1F2027;
	private static final int COLOR_SIDEBAR = 0xFF1A1B21;
	private static final int COLOR_CARD = 0xFF22232B;
	private static final int COLOR_BORDER = 0x2AFFFFFF;
	private static final int COLOR_ACCENT = 0xFFE3A33C;
	private static final int COLOR_TEXT = 0xFFE8E9EE;
	private static final int COLOR_MUTED = 0xFF9A9DA8;
	private static final int COLOR_FAINT = 0xFF6E7180;

	private static final int NAV_BTN_H = 22;
	private static final int TAB_BTN_H = 18;

	/** Sidebar sections. */
	enum Section {
		MODULES("Modules"),
		PROFILES("Profiles"),
		FRIENDS("Friends"),
		KEYBINDS("Keybinds"),
		WAYPOINTS("Waypoints"),
		GENERAL("General");

		final String title;

		Section(String title) {
			this.title = title;
		}
	}

	/** Module category tabs (docs/DESIGN.md §5). Counts fill in with modules. */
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

	private Section section = Section.MODULES;
	private Category category = Category.ALL;
	private String searchText = "";

	private final List<AbstractWidget> widgets = new ArrayList<>();
	private final Map<Section, Button> navButtons = new EnumMap<>(Section.class);
	private final Map<Category, Button> tabButtons = new EnumMap<>(Category.class);
	private EditBox searchBox;

	public FableScreen() {
		super(Component.literal("Fable"));
	}

	// ---------------------------------------------------------------- layout

	/** @return {x, y, width, height} of the centered panel. */
	private int[] panelBounds() {
		int pw = Math.min(this.width - 24, 720);
		int ph = Math.min(this.height - 24, 420);
		pw = Math.max(pw, Math.min(this.width - 8, 320));
		ph = Math.max(ph, Math.min(this.height - 8, 240));
		return new int[]{(this.width - pw) / 2, (this.height - ph) / 2, pw, ph};
	}

	private int sidebarWidth(int panelW) {
		return panelW >= 600 ? 168 : 132;
	}

	// ---------------------------------------------------------------- widgets

	@Override
	protected void init() {
		if (this.searchBox != null) {
			this.searchText = this.searchBox.getValue();
		}
		this.widgets.clear();
		this.navButtons.clear();
		this.tabButtons.clear();
		this.searchBox = null;

		int[] p = panelBounds();
		int px = p[0], py = p[1], pw = p[2], ph = p[3];
		int sidebarW = sidebarWidth(pw);
		int contentX = px + sidebarW + 14;
		int contentW = pw - sidebarW - 28;

		// Close button, top-right of the panel (Esc works too).
		addButton(px + pw - 30, py + 8, 22, 22, "X", btn -> this.onClose());

		// Sidebar navigation.
		int y = py + 46;
		for (Section s : Section.values()) {
			if (s == Section.GENERAL) {
				continue; // pinned to the bottom, under the CLIENT label
			}
			Button b = addButton(px + 10, y, sidebarW - 20, NAV_BTN_H, s.title, btn -> {
				this.section = s;
				this.rebuildWidgets();
			});
			this.navButtons.put(s, b);
			y += NAV_BTN_H + 4;
		}
		Button general = addButton(px + 10, py + ph - 40, sidebarW - 20, NAV_BTN_H,
			Section.GENERAL.title, btn -> {
				this.section = Section.GENERAL;
				this.rebuildWidgets();
			});
		this.navButtons.put(Section.GENERAL, general);
		this.navButtons.forEach((s, b) -> b.active = s != this.section);

		if (this.section != Section.MODULES) {
			return;
		}

		// Filter box in the header (live text is polled in render()).
		int searchW = Math.min(170, Math.max(contentW - 220, 90));
		this.searchBox = new EditBox(this.font, contentX + contentW - searchW - 30, py + 9, searchW, 20,
			Component.literal("Filter mods"));
		this.searchBox.setMaxLength(64);
		this.searchBox.setHint(Component.literal("Filter mods"));
		if (!this.searchText.isEmpty()) {
			this.searchBox.setValue(this.searchText);
		}
		this.addRenderableWidget(this.searchBox);
		this.widgets.add(this.searchBox);

		// Category tabs.
		int tabX = contentX;
		int tabY = py + 38;
		for (Category c : Category.values()) {
			String label = tabLabel(c);
			int w = this.font.width(label) + 14;
			if (tabX + w > contentX + contentW) {
				break;
			}
			Button b = addButton(tabX, tabY, w, TAB_BTN_H, label, btn -> {
				this.category = c;
				this.rebuildWidgets();
			});
			b.active = c != this.category;
			this.tabButtons.put(c, b);
			tabX += w + 4;
		}
	}

	private String tabLabel(Category c) {
		// No modules exist yet, so every count is honestly 0 for now.
		return c.title + " 0";
	}

	private Button addButton(int x, int y, int w, int h, String label, Consumer<Button> onPress) {
		Button b = Button.builder(Component.literal(label), onPress).bounds(x, y, w, h).build();
		this.addRenderableWidget(b);
		this.widgets.add(b);
		return b;
	}

	@Override
	public void onClose() {
		this.minecraft.setScreen(null);
	}

	// ---------------------------------------------------------------- drawing

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		if (this.searchBox != null) {
			this.searchText = this.searchBox.getValue();
		}

		int[] p = panelBounds();
		int px = p[0], py = p[1], pw = p[2], ph = p[3];
		int sidebarW = sidebarWidth(pw);
		int contentX = px + sidebarW + 14;
		int contentW = pw - sidebarW - 28;
		int contentRight = contentX + contentW;

		// Dimmed game behind, then the panel itself.
		graphics.fill(0, 0, this.width, this.height, COLOR_DIM);
		graphics.fill(px, py, px + pw, py + ph, COLOR_PANEL);
		graphics.renderOutline(px, py, pw, ph, COLOR_BORDER);

		// Sidebar.
		graphics.fill(px, py, px + sidebarW, py + ph, COLOR_SIDEBAR);
		graphics.vLine(px + sidebarW, py, py + ph, COLOR_BORDER);
		graphics.drawString(this.font, "FABLE", px + 12, py + 12, COLOR_ACCENT, true);
		graphics.drawString(this.font, "Minecraft 1.21.11", px + 12, py + 23, COLOR_FAINT, false);
		Button activeNav = this.navButtons.get(this.section);
		if (activeNav != null) {
			graphics.fill(px + 4, activeNav.getY(), px + 7, activeNav.getY() + NAV_BTN_H, COLOR_ACCENT);
		}
		graphics.drawString(this.font, "CLIENT", px + 12, py + ph - 54, COLOR_FAINT, false);

		// Header title + active-tab underline.
		graphics.drawString(this.font, this.section.title, contentX, py + 12, COLOR_TEXT, true);
		if (this.section == Section.MODULES) {
			Button activeTab = this.tabButtons.get(this.category);
			if (activeTab != null) {
				int tabW = this.font.width(tabLabel(this.category));
				graphics.fill(activeTab.getX(), activeTab.getY() + TAB_BTN_H, activeTab.getX() + tabW,
					activeTab.getY() + TAB_BTN_H + 2, COLOR_ACCENT);
			}
		}

		drawEmptyState(graphics, contentX, this.section == Section.MODULES ? py + 66 : py + 40,
			contentW, py + ph - 14);

		// Widgets (nav, tabs, search, close) always on top.
		for (AbstractWidget widget : this.widgets) {
			widget.render(graphics, mouseX, mouseY, delta);
		}
	}

	private void drawEmptyState(GuiGraphics graphics, int x, int y, int w, int h) {
		int right = x + w;
		int bottom = y + h;
		int cx = x + w / 2;

		graphics.fill(x, y, right, bottom, COLOR_CARD);
		graphics.renderOutline(x, y, w, h, COLOR_BORDER);

		// Small accent mark above the heading.
		graphics.fill(cx - 6, y + 20, cx + 6, y + 32, COLOR_ACCENT);

		String heading;
		String[] lines;
		switch (this.section) {
			case MODULES -> {
				if (this.searchText.isEmpty()) {
					heading = "No modules yet";
					lines = new String[]{
						"Modules land next: Combat, Movement, Render (ESP),",
						"Player, World, HUD and Misc — see docs/DESIGN.md \u00A75.",
						this.category == Category.ALL ? "" : "Active category: " + this.category.title
					};
				} else {
					heading = "No matches for \"" + this.searchText + "\"";
					lines = new String[]{"There are no modules in this build yet."};
				}
			}
			case PROFILES -> {
				heading = "No profiles yet";
				lines = new String[]{
					"Profiles (module states, binds, HUD layout) arrive",
					"with the module system, stored in config/fable/profiles/."
				};
			}
			case FRIENDS -> {
				heading = "No friends yet";
				lines = new String[]{
					"Friends get their own colour in ESP and a HUD list.",
					"The list will live in config/fable/friends.json."
				};
			}
			case KEYBINDS -> {
				heading = "Keybinds";
				lines = new String[]{
					"Open Fable GUI \u2014 Right Shift",
					"Rebind anytime in Options > Controls > Fable.",
					"Module binds appear here as modules land."
				};
			}
			case WAYPOINTS -> {
				heading = "No waypoints yet";
				lines = new String[]{
					"Waypoints (coords, bases, death locations) land",
					"with the World modules."
				};
			}
			case GENERAL -> {
				heading = "General";
				lines = new String[]{
					"Fable 0.2.0 \u2014 Minecraft 1.21.11, Fabric Loader, bundled Fabric API.",
					"Accent colour, GUI scale and panic key land with modules.",
					"Right Shift reopens this screen anywhere."
				};
			}
			default -> {
				heading = this.section.title;
				lines = new String[0];
			}
		}

		int textY = y + 46;
		graphics.drawString(this.font, heading, cx - this.font.width(heading) / 2, textY, COLOR_TEXT, true);
		textY += 16;
		for (String line : lines) {
			if (!line.isEmpty()) {
				centered(graphics, line, cx, textY, COLOR_MUTED);
				textY += 11;
			}
		}
	}

	private void centered(GuiGraphics graphics, String text, int cx, int y, int color) {
		graphics.drawString(this.font, text, cx - this.font.width(text) / 2, y, color, false);
	}
}
