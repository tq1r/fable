/*
 * Fable Client — ClickGUI category panel (1.21.11).
 *
 * Right-clicking a module opens a separate floating {@link SettingsPanel}
 * via {@link ClickGui#openSettings(dev.fable.client.module.Module)}. The
 * panel body is JUST module rows (with the pill toggle).
 */
package dev.fable.client.gui;

import dev.fable.client.FableClient;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.modules.client.ThemePresetModule;
import dev.fable.client.render.nanovg.NVGRenderer;
import dev.fable.client.theme.Theme;
import dev.fable.client.util.Animation;
import dev.fable.client.util.ColorUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class FablePanel {
	public static final int WIDTH = 140;
	public static final int HEADER_H = 28;
	public static final int MAX_BODY_H = 300;
	public static final int ENTRY_H = 22;
	public static final int PADDING_X = 6;
	public static final int SCROLLBAR_W = 3;
	public static final int RADIUS_TOP = 12;
	public static final int RADIUS_BOTTOM = 12;
	// Derived widths (used by render / mouse-hit code in place of the legacy
	// hard-coded 190 (settings inner width) and 187 (module-row width)).
	public static final int SETTINGS_W = WIDTH - 2 * PADDING_X;       // 128
	public static final int ROW_W = SETTINGS_W - SCROLLBAR_W;         // 125
	// Pill toggle (iOS-style switch) dimensions.
	private static final int PILL_W = 28;
	private static final int PILL_H = 14;
	private static final int PILL_KNOB = 8;
	private static final int PILL_KNOB_INSET = 3;
	private static final int PILL_TRACK_OFF = -12827319;   // dark grey
	private final Kind kind;
	private final Category category;
	private final String title;
	private LogsPanel logsPanel = null;
	private double x;
	private double y;
	private boolean collapsed = false;
	// Smooth (framerate-independent) scroll offsets — doubles so the easing
	// factor `1 - exp(-15*dt)` can interpolate them without rounding loss.
	private double scrollOffset = 0;
	private double scrollTargetOffset = 0;
	private int maxScroll = 0;
	private boolean dragging = false;
	private double dragOffsetX;
	private double dragOffsetY;
	private boolean movedDuringDrag = false;
	private double pressMouseX;
	private double pressMouseY;
	// Per-module toggle/hover animations keyed by module name.
	private final Map<String, Animation> moduleToggleAnims = new HashMap<String, Animation>();
	private final Map<String, Animation> moduleHoverAnims = new HashMap<String, Animation>();
	// Single header-hover animation per panel.
	private final Animation headerHoverAnim = new Animation(10.0);
	// Frame delta tracking for framerate-independent smoothing.
	private long lastFrameNanos = 0L;

	public FablePanel(Kind kind, Category category, String title, double x, double y) {
		this.kind = kind;
		this.category = category;
		this.title = title;
		this.x = x;
		this.y = y;
		if (kind == Kind.LOGS) {
			this.logsPanel = new LogsPanel();
		}
	}

	public Kind getKind() {
		return this.kind;
	}

	public Category getCategory() {
		return this.category;
	}

	public String getTitle() {
		return this.title;
	}

	public double getX() {
		return this.x;
	}

	public double getY() {
		return this.y;
	}

	public boolean isCollapsed() {
		return this.collapsed;
	}

	public boolean isDragging() {
		return this.dragging;
	}

	public void setPosition(double x, double y) {
		this.x = x;
		this.y = y;
	}

	public void setCollapsed(boolean collapsed) {
		this.collapsed = collapsed;
	}

	public int getHeight() {
		if (this.collapsed) {
			return HEADER_H;
		}
		return HEADER_H + Math.min(MAX_BODY_H, this.computeContentHeight());
	}

	private int computeContentHeight() {
		if (this.kind == Kind.CREDITS) {
			return 200;
		}
		if (this.kind == Kind.LOGS) {
			return 400;
		}
		List<Module> modules = this.visibleModules(ClickGui.searchQuery);
		// Body is now JUST module rows — no inline settings drawer.
		return 4 + modules.size() * ENTRY_H + 4;
	}

	private List<Module> visibleModules(String searchQuery) {
		ArrayList<Module> all = new ArrayList<Module>();
		if (this.kind == Kind.CREDITS) {
			return all;
		}
		if (this.kind == Kind.THEME) {
			// Theme panel: list all THEME-category modules (CustomColorsModule
			// + one ThemePresetModule per theme preset).
			for (Module m : FableClient.MODULES.getModulesByCategory(Category.THEME)) {
				if (searchQuery != null && !searchQuery.isEmpty() && !m.getName().toLowerCase().contains(searchQuery.toLowerCase())) continue;
				all.add(m);
			}
			return all;
		}
		if (this.category == null) {
			return all;
		}
		for (Module m : FableClient.MODULES.getModulesByCategory(this.category)) {
			if (searchQuery != null && !searchQuery.isEmpty() && !m.getName().toLowerCase().contains(searchQuery.toLowerCase())) continue;
			all.add(m);
		}
		return all;
	}

	// -- Animation helpers ----------------------------------------------------

	private Animation toggleAnimFor(Module m) {
		Animation a = this.moduleToggleAnims.get(m.getName());
		if (a == null) {
			a = new Animation(14.0);
			// Jump to the current enabled state on first sight so we don't
			// animate from 0->1 when a module is already enabled at GUI open.
			a.jump(m.isEnabled() ? 1.0 : 0.0);
			this.moduleToggleAnims.put(m.getName(), a);
		}
		return a;
	}

	private Animation hoverAnimFor(Module m) {
		Animation a = this.moduleHoverAnims.get(m.getName());
		if (a == null) {
			a = new Animation(12.0);
			a.jump(0.0);
			this.moduleHoverAnims.put(m.getName(), a);
		}
		return a;
	}

	private double frameDt() {
		long now = System.nanoTime();
		double dt = this.lastFrameNanos == 0L ? 0.016 : (double) (now - this.lastFrameNanos) / 1000000000.0;
		this.lastFrameNanos = now;
		if (dt < 0.0) dt = 0.0;
		if (dt > 0.1) dt = 0.1;
		return dt;
	}

	private void tickAnimations(double dt, int mouseX, int mouseY, String searchQuery) {
		// Smooth scroll: 1 - exp(-15*dt) is framerate-independent.
		double scrollFactor = 1.0 - Math.exp(-15.0 * dt);
		this.scrollOffset += (this.scrollTargetOffset - this.scrollOffset) * scrollFactor;
		if (Math.abs(this.scrollTargetOffset - this.scrollOffset) < 0.5) {
			this.scrollOffset = this.scrollTargetOffset;
		}
		// Header hover: cream-tinted overlay fades in when mouse is over the header.
		boolean headerHovered = mouseX >= (int) this.x && mouseX <= (int) this.x + WIDTH
				&& mouseY >= (int) this.y && mouseY <= (int) this.y + HEADER_H;
		this.headerHoverAnim.setTarget(headerHovered ? 1.0 : 0.0);
		this.headerHoverAnim.update(dt);
		// Per-module toggle + hover animations (only for kinds that render a module list).
		if (this.kind != Kind.CREDITS && this.kind != Kind.LOGS) {
			List<Module> modules = this.visibleModules(searchQuery);
			int bodyY = (int) this.y + HEADER_H;
			int rowX = (int) this.x + PADDING_X;
			int rowW = ROW_W;
			int entryY = bodyY + 4 - (int) Math.round(this.scrollOffset);
			for (Module m : modules) {
				Animation toggle = this.toggleAnimFor(m);
				toggle.setTarget(m.isEnabled() ? 1.0 : 0.0);
				toggle.update(dt);
				boolean hovered = !this.collapsed
						&& mouseX >= rowX && mouseX <= rowX + rowW
						&& mouseY >= entryY && mouseY < entryY + ENTRY_H;
				Animation hover = this.hoverAnimFor(m);
				hover.setTarget(hovered ? 1.0 : 0.0);
				hover.update(dt);
				entryY += ENTRY_H;
			}
		}
	}

	// -- Rendering -----------------------------------------------------------

	public void renderNvg(NVGRenderer vg, double alpha) {
		if (vg == null) {
			return;
		}
		int panelH = this.getHeight();
		float a = (float) Math.max(0.0, Math.min(1.0, alpha));
		// Subtle depth glow behind the panel — small spread + low alpha keeps it
		// restrained (just enough so panels don't look completely flat).
		int glowColor = ColorUtil.withAlpha(ClickGui.CREAM, (double) a * 0.15);
		vg.glow((float) this.x, (float) this.y, (float) WIDTH, (float) panelH, 14.0f, 5.0f, glowColor);
		// Entire panel (header + body) as a single rounded-rect with all 4
		// corners at 14px.
		vg.rect((float) this.x, (float) this.y, (float) WIDTH, (float) panelH, 14.0f, ColorUtil.withAlpha(ClickGui.PANEL, a));
		// Header separator line drawn INSIDE the panel (just below the header).
		// Restrained 0.5 alpha so it doesn't dominate the panel chrome.
		if (!this.collapsed) {
			vg.line((float) this.x + 1.0f, (float) this.y + (float) HEADER_H, (float) this.x + (float) WIDTH - 1.0f, (float) this.y + (float) HEADER_H, 1.0f, ColorUtil.withAlpha(ClickGui.LINE, a * 0.5));
		}
		vg.rectOutline((float) this.x, (float) this.y, (float) WIDTH, (float) panelH, 14.0f, 1.0f, ColorUtil.withAlpha(ClickGui.LINE, a));
	}

	public void render(GuiGraphics ctx, double alpha, int mouseX, int mouseY, String searchQuery) {
		int ix = (int) this.x;
		int iy = (int) this.y;
		// Tick all per-frame animations using a real frame delta so the easing
		// is framerate-independent.
		this.tickAnimations(this.frameDt(), mouseX, mouseY, searchQuery);
		this.renderHeaderText(ctx, ix, iy, alpha, mouseX, mouseY);
		if (this.collapsed) {
			return;
		}
		int bodyY = iy + HEADER_H;
		int bodyH = this.getHeight() - HEADER_H;
		if (this.kind == Kind.CREDITS) {
			ctx.enableScissor(ix, bodyY, ix + FablePanel.WIDTH, bodyY + bodyH);
			try {
				this.renderCreditsBody(ctx, ix, bodyY, bodyH, alpha);
			} finally {
				ctx.disableScissor();
			}
			return;
		}
		if (this.kind == Kind.LOGS) {
			if (this.logsPanel != null) {
				ctx.enableScissor(ix, bodyY, ix + FablePanel.WIDTH, bodyY + bodyH);
				try {
					this.logsPanel.render(ctx, ix, bodyY, WIDTH, bodyH, alpha, mouseX, mouseY);
				} finally {
					ctx.disableScissor();
				}
			}
			return;
		}
		List<Module> modules = this.visibleModules(searchQuery);
		if (modules.isEmpty()) {
			String msg = searchQuery != null && !searchQuery.isEmpty() ? "no matches" : "(empty)";
			int w = FableClient.MC.font.width(msg);
			ctx.enableScissor(ix, bodyY, ix + FablePanel.WIDTH, bodyY + bodyH);
			try {
				ctx.drawString(FableClient.MC.font, msg, ix + WIDTH / 2 - w / 2, bodyY + 20, ColorUtil.withAlpha(ClickGui.MUTED, alpha), false);
			} finally {
				ctx.disableScissor();
			}
			return;
		}
		// Clamp scroll after the smoothing tick.
		int contentH = this.computeContentHeight();
		this.maxScroll = Math.max(0, contentH - bodyH);
		if (this.scrollOffset > (double) this.maxScroll) {
			this.scrollOffset = this.maxScroll;
			this.scrollTargetOffset = this.maxScroll;
		}
		if (this.scrollOffset < 0.0) {
			this.scrollOffset = 0.0;
			this.scrollTargetOffset = 0.0;
		}
		// Wrap the body content (module entries + scrollbar) in a scissor
		// region so nothing visually escapes the rounded panel.
		ctx.enableScissor(ix, bodyY, ix + FablePanel.WIDTH, bodyY + bodyH);
		try {
			int entryY = bodyY + 4 - (int) Math.round(this.scrollOffset);
			for (Module m : modules) {
				if (entryY + ENTRY_H < bodyY) {
					entryY += ENTRY_H;
					continue;
				}
				if (entryY > bodyY + bodyH) break;
				this.renderModuleEntry(ctx, m, ix + PADDING_X, entryY, ROW_W, alpha, mouseX, mouseY);
				entryY += ENTRY_H;
			}
			if (this.maxScroll > 0) {
				int trackX = ix + WIDTH - SCROLLBAR_W - 2;
				int trackY = bodyY + 2;
				int trackH = bodyH - 4;
				// Scrollbar track (3px wide) — rounded with r=1 (clamped by
				// fillRoundedRect) for visual consistency with the rest of
				// the panel chrome.
				ClickGui.fillRoundedRect(ctx, trackX, trackY, SCROLLBAR_W, trackH, 2, ColorUtil.withAlpha(ClickGui.LINE, alpha * 0.4));
				double thumbFrac = (double) this.scrollOffset / (double) this.maxScroll;
				int thumbH = Math.max(20, (int) ((double) trackH * (double) bodyH / (double) (bodyH + this.maxScroll)));
				int thumbY = trackY + (int) ((double) (trackH - thumbH) * thumbFrac);
				ClickGui.fillRoundedRect(ctx, trackX, thumbY, SCROLLBAR_W, thumbH, 2, ColorUtil.withAlpha(ClickGui.CREAM, alpha));
			}
		} finally {
			ctx.disableScissor();
		}
	}

	private void renderHeaderText(GuiGraphics ctx, int ix, int iy, double alpha, int mouseX, int mouseY) {
		// Header hover: cream-tinted overlay fades in. Rounded at the panel
		// radius so the overlay stays inside the panel's rounded corners.
		double hoverT = this.headerHoverAnim.getValue();
		if (hoverT > 0.01) {
			ClickGui.fillRoundedRect(ctx, ix, iy, WIDTH, HEADER_H, 14, ColorUtil.withAlpha(ClickGui.CREAM, alpha * 0.08 * hoverT));
		}
		// Category icon — renders the Minecraft item texture for this category.
		int iconSize = 14;
		int iconX = ix + 5;
		int iconY = iy + (HEADER_H - iconSize) / 2;
		Identifier iconId = getCategoryIcon(this.category, this.kind);
		if (iconId != null) {
			ctx.blit(RenderPipelines.GUI_TEXTURED, iconId, iconX, iconY, 0.0f, 0.0f, iconSize, iconSize, 16, 16);
		} else {
			ctx.fill(iconX, iconY, iconX + iconSize, iconY + iconSize, ColorUtil.withAlpha(ClickGui.CREAM, alpha));
		}
		// Category name (UPPERCASE) after the icon + 4px gap.
		String name = this.title.toUpperCase();
		ctx.drawString(FableClient.MC.font, name, ix + 6 + iconSize + 4, iy + (HEADER_H - FableClient.MC.font.lineHeight) / 2 + 1, ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);
		// Count pill (far right) — only for STANDARD panels with a category.
		// pillXLeft = right edge available for the chevron (so the chevron
		// never overlaps the pill). Default = ix + WIDTH - 8.
		int chevronRightEdge = ix + WIDTH - 8;
		if (this.kind == Kind.STANDARD && this.category != null) {
			int totalCount = FableClient.MODULES.getModulesByCategory(this.category).size();
			int enabledCount = 0;
			for (Module m : FableClient.MODULES.getModulesByCategory(this.category)) {
				if (!m.isEnabled()) continue;
				++enabledCount;
			}
			String countText = String.valueOf(totalCount);
			int countW = FableClient.MC.font.width(countText);
			int pillW = countW + 10;
			int pillH = 14;
			int pillX = ix + WIDTH - pillW - 8;
			int pillY = iy + (HEADER_H - pillH) / 2;
			// Rounded count pill (r=5) — consistent with the cycle pill
			// aesthetic in SettingRenderer. No more L-bracket borders.
			int pillBg = enabledCount > 0 ? 0x20808088 : 0x10000000;
			ClickGui.fillRoundedRect(ctx, pillX, pillY, pillW, pillH, 5, ColorUtil.withAlpha(pillBg, alpha));
			int bColor = enabledCount > 0 ? -11183534 : ClickGui.LINE;
			ClickGui.strokeRoundedRect(ctx, pillX, pillY, pillW, pillH, 5, ColorUtil.withAlpha(bColor, alpha));
			int cColor = enabledCount > 0 ? ClickGui.TEXT : ClickGui.MUTED;
			ctx.drawString(FableClient.MC.font, countText, pillX + 5, pillY + (pillH - 8) / 2 + 1, ColorUtil.withAlpha(cColor, alpha), false);
			// Chevron sits to the LEFT of the count pill so they never overlap.
			chevronRightEdge = pillX - 4;
		}
		// Chevron — collapse-state indicator (▽ collapsed, ▸ expanded).
		// Drawn just inside chevronRightEdge so it sits to the left of either
		// the count pill or the right edge of the panel.
		String chevron = this.collapsed ? "\u25be" : "\u25b8";
		int chevronW = FableClient.MC.font.width(chevron);
		ctx.drawString(FableClient.MC.font, chevron, chevronRightEdge - chevronW, iy + (HEADER_H - FableClient.MC.font.lineHeight) / 2 + 1, ColorUtil.withAlpha(ClickGui.MUTED, alpha), false);
	}

	private void renderModuleEntry(GuiGraphics ctx, Module m, int rowX, int rowY, int rowW, double alpha, int mouseX, int mouseY) {
		// Theme preset rows render as compact rows with a colored dot (no pill
		// toggle) — per ref: "render as compact rows with a colored dot, not as
		// toggle switches". Active preset = filled dot, inactive = empty dot.
		if (m instanceof ThemePresetModule) {
			this.renderThemePresetEntry(ctx, (ThemePresetModule) m, rowX, rowY, rowW, alpha, mouseX, mouseY);
			return;
		}
		boolean enabled = m.isEnabled();
		// Toggle animation: 0=off, 1=on. Drives the pill bg color + knob slide.
		double toggleT = this.toggleAnimFor(m).getValue();
		// Hover animation: row background highlight fades in/out.
		double hoverT = this.hoverAnimFor(m).getValue();
		// Rounded backgrounds (r=4) keep the row chrome consistent with the rest
		// of the panel — no more flat ctx.fill rectangles.
		if (hoverT > 0.01) {
			ClickGui.fillRoundedRect(ctx, rowX - 2, rowY, rowW + 4, ENTRY_H, 4, ColorUtil.withAlpha(ClickGui.CREAM, alpha * 0.08 * hoverT));
		}
		// Left accent bar removed per ref ("NO left accent bar").
		int nameColor = enabled ? ClickGui.TEXT : ClickGui.MUTED;
		ctx.drawString(FableClient.MC.font, m.getName(), rowX + 4, rowY + (FablePanel.ENTRY_H - FableClient.MC.font.lineHeight) / 2, ColorUtil.withAlpha(nameColor, alpha), false);
		// ---- Pill toggle (iOS-style switch) --------------------------------
		// OFF: dark grey pill (28x14) with knob on the left.
		// ON : accent-colored pill with knob on the right.
		// Knob slides between left (off) and right (on) interpolated by toggleT.
		int pillX = rowX + rowW - PILL_W + 2;
		int pillY = rowY + (ENTRY_H - PILL_H) / 2;
		// Interpolate pill background: track-off (grey) -> accent (cream).
		int offR = (PILL_TRACK_OFF >> 16) & 0xFF;
		int offG = (PILL_TRACK_OFF >> 8) & 0xFF;
		int offB = PILL_TRACK_OFF & 0xFF;
		int onR = (ClickGui.CREAM >> 16) & 0xFF;
		int onG = (ClickGui.CREAM >> 8) & 0xFF;
		int onB = ClickGui.CREAM & 0xFF;
		int pillR = (int) Math.round(offR + (onR - offR) * toggleT);
		int pillG = (int) Math.round(offG + (onG - offG) * toggleT);
		int pillB = (int) Math.round(offB + (onB - offB) * toggleT);
		int pillColor = (pillR << 16) | (pillG << 8) | pillB;
		ClickGui.fillRoundedRect(ctx, pillX, pillY, PILL_W, PILL_H, PILL_H / 2, ColorUtil.withAlpha(pillColor, alpha));
		// Knob: 8px circle (fillRoundedRect with r = knobSize/2 = 4).
		int knobRange = PILL_W - PILL_KNOB - 2 * PILL_KNOB_INSET;
		int knobX = pillX + PILL_KNOB_INSET + (int) Math.round(knobRange * toggleT);
		int knobY = pillY + (PILL_H - PILL_KNOB) / 2;
		ClickGui.fillRoundedRect(ctx, knobX, knobY, PILL_KNOB, PILL_KNOB, PILL_KNOB / 2, ColorUtil.withAlpha(ClickGui.TEXT, alpha));
	}

	private void renderThemePresetEntry(GuiGraphics ctx, ThemePresetModule tpm, int rowX, int rowY, int rowW, double alpha, int mouseX, int mouseY) {
		Theme preset = tpm.getPreset();
		boolean active = tpm.isEnabled();
		// Hover animation: row background highlight fades in/out (matches the
		// regular module-row hover tint).
		double hoverT = this.hoverAnimFor(tpm).getValue();
		if (hoverT > 0.01) {
			ClickGui.fillRoundedRect(ctx, rowX - 2, rowY, rowW + 4, ENTRY_H, 4, ColorUtil.withAlpha(ClickGui.CREAM, alpha * 0.08 * hoverT));
		}
		// Theme name (left) — TEXT when active, MUTED when inactive.
		int nameColor = active ? ClickGui.TEXT : ClickGui.MUTED;
		ctx.drawString(FableClient.MC.font, tpm.getName(), rowX + 4, rowY + (ENTRY_H - FableClient.MC.font.lineHeight) / 2, ColorUtil.withAlpha(nameColor, alpha), false);
		// Colored dot (right) — filled if active, empty outline if inactive.
		// Dot color = the theme's accent color so each row previews its theme.
		int dotSize = 8;
		int dotX = rowX + rowW - dotSize - 6;
		int dotY = rowY + (ENTRY_H - dotSize) / 2;
		if (active) {
			// Filled dot — solid accent color.
			ClickGui.fillRoundedRect(ctx, dotX, dotY, dotSize, dotSize, dotSize / 2, ColorUtil.withAlpha(preset.accent, alpha));
		} else {
			// Empty dot — thin outline in the accent color at reduced alpha
			// so inactive rows still hint at their theme color.
			ClickGui.strokeRoundedRect(ctx, dotX, dotY, dotSize, dotSize, dotSize / 2, ColorUtil.withAlpha(preset.accent, alpha * 0.7));
		}
	}

	private void renderCreditsBody(GuiGraphics ctx, int ix, int bodyY, int bodyH, double alpha) {
		String[] lines = new String[] { "FABLE CLIENT v" + FableClient.VERSION, "", "Authors:", "  tq1r", "  b1eed", "", "Visual-only client for 2b2t.", "Zero outbound packets.", "", "Press RSHIFT to close.", "F8 to edit HUD." };
		int y = bodyY + 12;
		for (String line : lines) {
			int w = FableClient.MC.font.width(line);
			ctx.drawString(FableClient.MC.font, line, ix + WIDTH / 2 - w / 2, y, ColorUtil.withAlpha(line.isEmpty() || line.endsWith(":") ? ClickGui.MUTED : ClickGui.TEXT, alpha), false);
			y += 12;
		}
	}

	public boolean onMouseClicked(double mouseX, double mouseY, int button) {
		if (mouseX >= this.x && mouseX <= this.x + (double) WIDTH && mouseY >= this.y && mouseY <= this.y + (double) HEADER_H) {
			if (button == 0) {
				this.dragging = true;
				this.movedDuringDrag = false;
				this.pressMouseX = mouseX;
				this.pressMouseY = mouseY;
				this.dragOffsetX = mouseX - this.x;
				this.dragOffsetY = mouseY - this.y;
			}
			if (button == 1) {
				this.collapsed = !this.collapsed;
			}
			return true;
		}
		if (this.collapsed) {
			return false;
		}
		if (mouseX < this.x || mouseX > this.x + (double) WIDTH) {
			return false;
		}
		if (mouseY < this.y + (double) HEADER_H || mouseY > this.y + (double) this.getHeight()) {
			return false;
		}
		if (this.kind == Kind.CREDITS) {
			return false;
		}
		if (this.kind == Kind.LOGS) {
			if (this.logsPanel != null) {
				int bodyY = (int) this.y + HEADER_H;
				int bodyH = this.getHeight() - HEADER_H;
				return this.logsPanel.mouseClicked(mouseX, mouseY, button, (int) this.x, bodyY, WIDTH, bodyH);
			}
			return false;
		}
		List<Module> modules = this.visibleModules(ClickGui.searchQuery);
		int bodyY = (int) this.y + HEADER_H;
		int rowX = (int) this.x + PADDING_X;
		int rowW = ROW_W;
		int entryY = bodyY + 4 - (int) Math.round(this.scrollOffset);
		for (Module m : modules) {
			if (mouseX >= (double) (rowX - 2) && mouseX <= (double) (rowX + rowW + 2) && mouseY >= (double) entryY && mouseY < (double) (entryY + ENTRY_H)) {
				if (button == 0) {
					m.toggle();
				} else if (button == 1) {
					// Open the separate floating SettingsPanel instead of
					// expanding settings inline. ClickGui owns the panel
					// instance — we just request it via the singleton.
					if (FableClient.CLICK_GUI != null) {
						FableClient.CLICK_GUI.openSettings(m);
					}
				} else if (button == 2) {
					m.setFavorite(!m.isFavorite());
				}
				return true;
			}
			entryY += ENTRY_H;
		}
		return false;
	}

	public void onMouseDragged(double mouseX, double mouseY, int button) {
		if (!this.dragging) {
			return;
		}
		double dx = mouseX - this.pressMouseX;
		double dy = mouseY - this.pressMouseY;
		if (Math.abs(dx) > 3.0 || Math.abs(dy) > 3.0) {
			this.movedDuringDrag = true;
		}
		if (this.movedDuringDrag) {
			this.x = mouseX - this.dragOffsetX;
			this.y = mouseY - this.dragOffsetY;
			int sw = FableClient.MC.getWindow().getGuiScaledWidth();
			int sh = FableClient.MC.getWindow().getGuiScaledHeight();
			if (this.x < 0.0) {
				this.x = 0.0;
			}
			if (this.y < 0.0) {
				this.y = 0.0;
			}
			if (this.x + (double) WIDTH > (double) sw) {
				this.x = sw - WIDTH;
			}
			if (this.y + (double) HEADER_H > (double) sh) {
				this.y = sh - HEADER_H;
			}
		}
	}

	public void onMouseReleased(double mouseX, double mouseY, int button) {
		if (this.dragging) {
			if (!this.movedDuringDrag) {
				this.collapsed = !this.collapsed;
			}
			this.dragging = false;
			this.movedDuringDrag = false;
			return;
		}
		// No inline settings anymore — slider drag-release is handled by
		// SettingsPanel.onMouseReleased via ClickGui routing.
	}

	public boolean onMouseScrolled(double mouseX, double mouseY, double amount) {
		if (this.collapsed) {
			return false;
		}
		if (mouseX < this.x || mouseX > this.x + (double) WIDTH) {
			return false;
		}
		if (mouseY < this.y + (double) HEADER_H || mouseY > this.y + (double) this.getHeight()) {
			return false;
		}
		if (this.kind == Kind.CREDITS) {
			return false;
		}
		if (this.kind == Kind.LOGS) {
			if (this.logsPanel != null) {
				this.logsPanel.mouseScrolled(amount);
				return true;
			}
			return false;
		}
		if (this.maxScroll <= 0) {
			return false;
		}
		this.scrollTargetOffset -= amount * 24.0;
		this.scrollTargetOffset = Math.max(0.0, Math.min((double) this.maxScroll, this.scrollTargetOffset));
		return true;
	}

	public void onSearchChanged(String searchQuery) {
		// No inline expandedModule to clear — just reset scroll.
		this.scrollOffset = 0;
		this.scrollTargetOffset = 0;
	}

	/**
	 * Returns the Minecraft item texture Identifier for the given category.
	 */
	private static Identifier getCategoryIcon(Category category, Kind kind) {
		if (kind == Kind.CREDITS) {
			return Identifier.fromNamespaceAndPath("minecraft", "textures/item/enchanted_book.png");
		}
		if (kind == Kind.LOGS) {
			return Identifier.fromNamespaceAndPath("minecraft", "textures/item/nether_star.png");
		}
		if (category == null) return null;
		switch (category) {
			case ESP:     return Identifier.fromNamespaceAndPath("minecraft", "textures/item/ender_eye.png");
			case VISUAL:  return Identifier.fromNamespaceAndPath("minecraft", "textures/item/spyglass.png");
			case WORLD:   return Identifier.fromNamespaceAndPath("minecraft", "textures/item/map.png");
			case RENDER:  return Identifier.fromNamespaceAndPath("minecraft", "textures/item/amethyst_shard.png");
			case HUD:     return Identifier.fromNamespaceAndPath("minecraft", "textures/item/clock_00.png");
			case THEME:   return Identifier.fromNamespaceAndPath("minecraft", "textures/item/nether_star.png");
			default:      return null;
		}
	}

	public enum Kind {
		STANDARD,
		THEME,
		CREDITS,
		LOGS;

	}
}
