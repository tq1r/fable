package dev.fable.client.gui;

import dev.fable.client.FableClient;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.ColorSetting;
import dev.fable.client.util.Animation;
import dev.fable.client.util.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Floating, draggable settings panel rendered on top of the ClickGUI grid.
 *
 *   ┌──────────────────────────────┐
 *   │ ⚙ Settings               [×]  │  ← top header (drag handle + close)
 *   ├──────────────────────────────┤
 *   │ ModuleName          [pill]   │  ← sub-header (bold module name + master toggle)
 *   ├──────────────────────────────┤
 *   │  setting row                  │
 *   │  setting row                  │  ← body (scissored + scrollable)
 *   │  ...                          │
 *   └──────────────────────────────┘
 *
 * All corners rounded at 8px. Background uses {@link ClickGui#PANEL}; outline
 * uses {@link ClickGui#LINE}. The body delegates to {@link SettingRenderer}
 * for the actual setting rows (toggle / slider / cycle / color / keybind).
 */
public final class SettingsPanel implements SettingHost {
	public static final int WIDTH = 220;
	public static final int HEADER_H = 28;        // top "⚙ Settings" header
	public static final int SUB_HEADER_H = 30;    // module name + master toggle
	public static final int MAX_BODY_H = 260;
	public static final int PADDING_X = 8;
	public static final int SCROLLBAR_W = 3;
	public static final int SETTINGS_W = WIDTH - 2 * PADDING_X;     // 204
	public static final int CLOSE_SIZE = 16;
	public static final int CLOSE_MARGIN = 6;
	private static final String GEAR_GLYPH = "\u2699"; // ⚙
	// Master toggle pill (iOS-style switch) — matches FablePanel's module pill.
	private static final int PILL_W = 30;
	private static final int PILL_H = 16;
	private static final int PILL_KNOB = 10;
	private static final int PILL_KNOB_INSET = 3;
	private static final int PILL_TRACK_OFF = -12827319;   // dark grey
	private static final int PILL_MARGIN = 8;

	private Module module;
	private double x;
	private double y;
	private ColorSetting colorPickerOpenFor = null;

	private boolean dragging = false;
	private double dragOffsetX;
	private double dragOffsetY;
	private boolean movedDuringDrag = false;
	private double pressMouseX;
	private double pressMouseY;

	// Smooth (framerate-independent) scroll offsets — doubles so the easing
	// factor `1 - exp(-15*dt)` can interpolate them without rounding loss.
	private double scrollOffset = 0;
	private double scrollTargetOffset = 0;
	private int maxScroll = 0;

	private long lastFrameNanos = 0L;

	// Master toggle animation (drives the iOS-style pill in the sub-header).
	private final Animation masterToggleAnim = new Animation(14.0);

	public SettingsPanel(Module module, double x, double y) {
		this.module = module;
		this.x = x;
		this.y = y;
		// Jump to the module's current enabled state on construction so we
		// don't see a fade-in from 0→1 when the panel opens for an
		// already-enabled module.
		this.masterToggleAnim.jump(module != null && module.isEnabled() ? 1.0 : 0.0);
	}

	public Module getModule() { return this.module; }
	public double getX() { return this.x; }
	public double getY() { return this.y; }
	public void setPosition(double x, double y) { this.x = x; this.y = y; }

	public boolean isDragging() { return this.dragging; }

	// -- SettingHost ---------------------------------------------------------

	@Override
	public boolean isColorPickerOpenFor(ColorSetting setting) {
		return this.colorPickerOpenFor == setting;
	}

	@Override
	public void openColorPicker(ColorSetting setting) {
		this.colorPickerOpenFor = setting;
	}

	@Override
	public void closeColorPicker() {
		this.colorPickerOpenFor = null;
	}

	// -- Layout --------------------------------------------------------------

	private int computeContentHeight() {
		return SettingRenderer.measureSettingsHeight(this.module, SETTINGS_W) + 8;
	}

	public int getHeight() {
		return HEADER_H + SUB_HEADER_H + Math.min(MAX_BODY_H, this.computeContentHeight());
	}

	public boolean contains(double mouseX, double mouseY) {
		return mouseX >= this.x && mouseX <= this.x + (double) WIDTH
				&& mouseY >= this.y && mouseY <= this.y + (double) this.getHeight();
	}

	private int closeX() { return (int) this.x + WIDTH - CLOSE_SIZE - CLOSE_MARGIN; }
	private int closeY() { return (int) this.y + (HEADER_H - CLOSE_SIZE) / 2; }

	// Master toggle pill position (inside the sub-header).
	private int pillX() { return (int) this.x + WIDTH - PILL_W - PILL_MARGIN; }
	private int pillY() { return (int) this.y + HEADER_H + (SUB_HEADER_H - PILL_H) / 2; }

	// -- Frame tick ----------------------------------------------------------

	private double frameDt() {
		long now = System.nanoTime();
		double dt = this.lastFrameNanos == 0L ? 0.016 : (double) (now - this.lastFrameNanos) / 1_000_000_000.0;
		this.lastFrameNanos = now;
		if (dt < 0.0) dt = 0.0;
		if (dt > 0.1) dt = 0.1;
		return dt;
	}

	// -- Rendering -----------------------------------------------------------

	public void render(GuiGraphics ctx, double alpha, int mouseX, int mouseY) {
		if (this.module == null) return;
		// Smooth scroll — framerate-independent easing.
		double dt = this.frameDt();
		double scrollFactor = 1.0 - Math.exp(-15.0 * dt);
		this.scrollOffset += (this.scrollTargetOffset - this.scrollOffset) * scrollFactor;
		if (Math.abs(this.scrollTargetOffset - this.scrollOffset) < 0.5) {
			this.scrollOffset = this.scrollTargetOffset;
		}
		// Master toggle animation — follows the module's current enabled state.
		this.masterToggleAnim.setTarget(this.module.isEnabled() ? 1.0 : 0.0);
		this.masterToggleAnim.update(dt);

		int ix = (int) this.x;
		int iy = (int) this.y;
		int panelH = this.getHeight();
		int subY = iy + HEADER_H;
		int bodyY = iy + HEADER_H + SUB_HEADER_H;
		int bodyH = panelH - HEADER_H - SUB_HEADER_H;

		// Background + outline + header separator lines — matches FablePanel chrome.
		ClickGui.fillRoundedRect(ctx, ix, iy, WIDTH, panelH, 8, ColorUtil.withAlpha(ClickGui.PANEL, alpha));
		// Separator below the top "Settings" header.
		ctx.fill(ix + 1, subY, ix + WIDTH - 1, subY + 1,
				ColorUtil.withAlpha(ClickGui.LINE, alpha * 0.5));
		// Separator below the sub-header (above the settings rows).
		ctx.fill(ix + 1, bodyY, ix + WIDTH - 1, bodyY + 1,
				ColorUtil.withAlpha(ClickGui.LINE, alpha * 0.5));
		ClickGui.strokeRoundedRect(ctx, ix, iy, WIDTH, panelH, 8, ColorUtil.withAlpha(ClickGui.LINE, alpha));

		this.renderHeader(ctx, ix, iy, alpha, mouseX, mouseY);
		this.renderSubHeader(ctx, ix, iy, alpha, mouseX, mouseY);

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

		// Scissor body so nothing escapes the rounded panel.
		ctx.enableScissor(ix, bodyY, ix + WIDTH, bodyY + bodyH);
		try {
			int rowY = bodyY + 4 - (int) Math.round(this.scrollOffset);
			SettingRenderer.render(ctx, this.module, ix + PADDING_X, rowY, SETTINGS_W, alpha, mouseX, mouseY, this);
			if (this.maxScroll > 0) {
				int trackX = ix + WIDTH - SCROLLBAR_W - 2;
				int trackY = bodyY + 2;
				int trackH = bodyH - 4;
				ClickGui.fillRoundedRect(ctx, trackX, trackY, SCROLLBAR_W, trackH, 2,
						ColorUtil.withAlpha(ClickGui.LINE, alpha * 0.4));
				double thumbFrac = this.scrollOffset / (double) this.maxScroll;
				int thumbH = Math.max(20, (int) ((double) trackH * (double) bodyH / (double) (bodyH + this.maxScroll)));
				int thumbY = trackY + (int) ((double) (trackH - thumbH) * thumbFrac);
				ClickGui.fillRoundedRect(ctx, trackX, thumbY, SCROLLBAR_W, thumbH, 2,
						ColorUtil.withAlpha(ClickGui.CREAM, alpha));
			}
		} finally {
			ctx.disableScissor();
		}
	}

	private void renderHeader(GuiGraphics ctx, int ix, int iy, double alpha, int mouseX, int mouseY) {
		// Gear glyph (left) — colored CREAM to signal the settings section.
		int glyphY = iy + (HEADER_H - FableClient.MC.font.lineHeight) / 2 + 1;
		ctx.drawString(FableClient.MC.font, GEAR_GLYPH, ix + 12, glyphY,
				ColorUtil.withAlpha(ClickGui.CREAM, alpha), false);
		int gearW = FableClient.MC.font.width(GEAR_GLYPH);
		// "Settings" label after the gear.
		String title = "Settings";
		ctx.drawString(FableClient.MC.font, title, ix + 12 + gearW + 6, glyphY,
				ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);

		// Close button (right). Subtle hover state — pill bg fills in on hover.
		int cx = this.closeX();
		int cy = this.closeY();
		boolean closeHover = mouseX >= cx && mouseX <= cx + CLOSE_SIZE && mouseY >= cy && mouseY <= cy + CLOSE_SIZE;
		if (closeHover) {
			ClickGui.fillRoundedRect(ctx, cx, cy, CLOSE_SIZE, CLOSE_SIZE, 4,
					ColorUtil.withAlpha(ClickGui.CREAM, alpha * 0.18));
		}
		// "×" glyph — centered in the close button.
		int glyphW = FableClient.MC.font.width("\u00d7");
		int glyphX = cx + (CLOSE_SIZE - glyphW) / 2;
		int glyphY2 = cy + (CLOSE_SIZE - FableClient.MC.font.lineHeight) / 2 + 1;
		ctx.drawString(FableClient.MC.font, "\u00d7", glyphX, glyphY2,
				ColorUtil.withAlpha(closeHover ? ClickGui.CREAM : ClickGui.MUTED, alpha), false);
	}

	private void renderSubHeader(GuiGraphics ctx, int ix, int iy, double alpha, int mouseX, int mouseY) {
		int subY = iy + HEADER_H;
		int pillX = this.pillX();
		int pillY = this.pillY();
		boolean pillHover = mouseX >= pillX && mouseX <= pillX + PILL_W
				&& mouseY >= pillY && mouseY <= pillY + PILL_H;
		if (pillHover) {
			ClickGui.fillRoundedRect(ctx, pillX - 3, pillY - 3, PILL_W + 6, PILL_H + 6, 6,
					ColorUtil.withAlpha(ClickGui.CREAM, alpha * 0.10));
		}
		// Module name (left). MC's font has no bold flag on drawString(...,boolean),
		// so we emulate bold by drawing twice with a 1px X offset.
		String name = this.module.getName();
		int nameY = subY + (SUB_HEADER_H - FableClient.MC.font.lineHeight) / 2 + 1;
		ctx.drawString(FableClient.MC.font, name, ix + 12, nameY,
				ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);
		ctx.drawString(FableClient.MC.font, name, ix + 13, nameY,
				ColorUtil.withAlpha(ClickGui.TEXT, alpha), false);

		// Master toggle pill (iOS-style, matches FablePanel module row pill).
		double toggleT = this.masterToggleAnim.getValue();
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
		ClickGui.fillRoundedRect(ctx, pillX, pillY, PILL_W, PILL_H, PILL_H / 2,
				ColorUtil.withAlpha(pillColor, alpha));
		int knobRange = PILL_W - PILL_KNOB - 2 * PILL_KNOB_INSET;
		int knobX = pillX + PILL_KNOB_INSET + (int) Math.round(knobRange * toggleT);
		int knobY = pillY + (PILL_H - PILL_KNOB) / 2;
		ClickGui.fillRoundedRect(ctx, knobX, knobY, PILL_KNOB, PILL_KNOB, PILL_KNOB / 2,
				ColorUtil.withAlpha(ClickGui.TEXT, alpha));
	}

	// -- Input ---------------------------------------------------------------

	/**
	 * @return true if this panel handled the click (caller should not propagate).
	 *         Note: clicking the X button is reported as handled, and the caller
	 *         ({@link ClickGui}) is responsible for calling closeSettings() — we
	 *         keep the side-effect out of the panel so the click test can be done
	 *         before any state mutation.
	 */
	public boolean onMouseClicked(double mouseX, double mouseY, int button) {
		if (!this.contains(mouseX, mouseY)) return false;
		// Close button (any button — but typically LMB).
		int cx = this.closeX();
		int cy = this.closeY();
		if (mouseX >= (double) cx && mouseX <= (double) (cx + CLOSE_SIZE)
				&& mouseY >= (double) cy && mouseY <= (double) (cy + CLOSE_SIZE)) {
			return true; // ClickGui will closeSettings().
		}
		// Master toggle pill (in the sub-header). LMB toggles the module.
		int pillX = this.pillX();
		int pillY = this.pillY();
		if (mouseX >= (double) pillX && mouseX <= (double) (pillX + PILL_W)
				&& mouseY >= (double) pillY && mouseY <= (double) (pillY + PILL_H)) {
			if (button == 0) {
				this.module.toggle();
				FableClient.CONFIG.scheduleSave();
			}
			return true;
		}
		// Drag handle: top header + sub-header (the area above the body rows).
		// Clicking the module-name text or anywhere outside the toggle pill
		// inside the header strip starts a drag.
		if (mouseX >= this.x && mouseX <= this.x + (double) WIDTH
				&& mouseY >= this.y && mouseY <= this.y + (double) (HEADER_H + SUB_HEADER_H)) {
			if (button == 0) {
				this.dragging = true;
				this.movedDuringDrag = false;
				this.pressMouseX = mouseX;
				this.pressMouseY = mouseY;
				this.dragOffsetX = mouseX - this.x;
				this.dragOffsetY = mouseY - this.y;
			}
			return true;
		}
		// Body — delegate to SettingRenderer.
		int bodyY = (int) this.y + HEADER_H + SUB_HEADER_H;
		int rowX = (int) this.x + PADDING_X;
		int entryY = bodyY + 4 - (int) Math.round(this.scrollOffset);
		return SettingRenderer.onMouseClicked(this.module, rowX, entryY, SETTINGS_W, mouseX, mouseY, button, this);
	}

	public void onMouseDragged(double mouseX, double mouseY, int button) {
		if (!this.dragging) return;
		double dx = mouseX - this.pressMouseX;
		double dy = mouseY - this.pressMouseY;
		if (Math.abs(dx) > 3.0 || Math.abs(dy) > 3.0) this.movedDuringDrag = true;
		if (this.movedDuringDrag) {
			this.x = mouseX - this.dragOffsetX;
			this.y = mouseY - this.dragOffsetY;
			int sw = FableClient.MC.getWindow().getGuiScaledWidth();
			int sh = FableClient.MC.getWindow().getGuiScaledHeight();
			if (this.x < 0.0) this.x = 0.0;
			if (this.y < 0.0) this.y = 0.0;
			if (this.x + (double) WIDTH > (double) sw) this.x = sw - WIDTH;
			if (this.y + (double) HEADER_H > (double) sh) this.y = sh - HEADER_H;
		}
	}

	public void onMouseDraggedSettings(double mouseX, double mouseY) {
		SettingRenderer.onMouseDragged(mouseX, mouseY, this);
	}

	public boolean onMouseReleased(double mouseX, double mouseY, int button) {
		if (this.dragging) {
			this.dragging = false;
			this.movedDuringDrag = false;
			return true;
		}
		SettingRenderer.onMouseReleased(mouseX, mouseY, button, this);
		return false;
	}

	public boolean onMouseScrolled(double mouseX, double mouseY, double amount) {
		if (!this.contains(mouseX, mouseY)) return false;
		if (this.maxScroll <= 0) return false;
		this.scrollTargetOffset -= amount * 24.0;
		this.scrollTargetOffset = Math.max(0.0, Math.min((double) this.maxScroll, this.scrollTargetOffset));
		return true;
	}
}
