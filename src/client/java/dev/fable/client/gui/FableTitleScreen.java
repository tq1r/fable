package dev.fable.client.gui;

import dev.fable.client.FableClient;
import dev.fable.client.gui.nano.NanoHook;
import dev.fable.client.gui.nano.NanoUi;

import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Fable's custom main menu, in the exact visual style of the old Aspirin
 * client (warm monochrome theme via {@link ThemePalette}, Monocraft font,
 * emblem + spaced wordmark over a dark backdrop with scrims, Aspirin pill
 * buttons). Rendered with NanoVG when available, with the same
 * GuiGraphics fallback as {@link FableScreen} otherwise (e.g. Vulkan
 * backend). Installed by MinecraftTitleMixin, which redirects every
 * vanilla TitleScreen here.
 */
public class FableTitleScreen extends TitleScreen {
	private static final float DW = 1560.0f;
	private static final float DH = 860.0f;

	private static final float BTN_W = 360.0f;
	private static final float BTN_H = 46.0f;
	private static final float BTN_X = DW / 2.0f - BTN_W / 2.0f;
	private static final float BTN_Y0 = 420.0f;
	private static final float BTN_GAP = 14.0f;

	private record Transform(float logicalW, float logicalH, float pixelRatio, float scale,
							 float offX, float offY, int fbW, int fbH, int guiW, int guiH) {
	}

	private int lastMouseGuiX;
	private int lastMouseGuiY;
	private float mouseX = -1000.0f;
	private float mouseY = -1000.0f;

	public FableTitleScreen() {
		super(false);
	}

	/**
	 * TitleScreen.init() would add the vanilla logo/widgets; we draw
	 * everything ourselves, so keep the widget list empty.
	 */
	@Override
	protected void init() {
	}

	/** Skip TitleScreen's fade/realms bookkeeping (its fields stay unset). */
	@Override
	public void tick() {
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		this.lastMouseGuiX = mouseX;
		this.lastMouseGuiY = mouseY;
		// Vanilla panorama background (TitleScreen.renderBackground);
		// NanoVG/fallback draw over it.
		this.renderBackground(graphics, mouseX, mouseY, delta);
		boolean nanoUnavailable = !NanoUi.glContextAvailable() || NanoUi.get().isUnavailable();
		boolean hookSilent = System.currentTimeMillis() - NanoHook.lastDrawMillis() > 1000L;
		if (nanoUnavailable || hookSilent) {
			drawFallback(graphics);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() != 0) {
			// No widgets are registered (init() is empty), so there is
			// nothing else to handle the click.
			return false;
		}
		Transform t = computeTransform();
		double mx = toDesignX(event.x(), t);
		double my = toDesignY(event.y(), t);
		Minecraft mc = Minecraft.getInstance();

		if (inside(mx, my, BTN_X, BTN_Y0, BTN_W, BTN_H)) {
			mc.setScreen(new SelectWorldScreen(this));
			return true;
		}
		if (inside(mx, my, BTN_X, BTN_Y0 + (BTN_H + BTN_GAP), BTN_W, BTN_H)) {
			mc.setScreen(new JoinMultiplayerScreen(this));
			return true;
		}
		if (inside(mx, my, BTN_X, BTN_Y0 + (BTN_H + BTN_GAP) * 2.0f, BTN_W, BTN_H)) {
			openMods(mc);
			return true;
		}
		float closeSize = 36.0f;
		if (inside(mx, my, DW / 2.0f - closeSize / 2.0f, DH - 64.0f, closeSize, closeSize)) {
			mc.stop();
			return true;
		}
		float gearX = DW - 54.0f;
		float gearY = DH - 46.0f;
		if (inside(mx, my, gearX - 19.0f, gearY - 19.0f, 38.0f, 38.0f)) {
			mc.setScreen(new OptionsScreen(this, mc.options));
			return true;
		}
		return false;
	}

	private void openMods(Minecraft mc) {
		try {
			if (FabricLoader.getInstance().isModLoaded("modmenu")) {
				Class<?> cls = Class.forName("com.terraformersmc.modmenu.gui.ModMenuScreen");
				net.minecraft.client.gui.screens.Screen mods =
					(net.minecraft.client.gui.screens.Screen) cls.getConstructor(net.minecraft.client.gui.screens.Screen.class).newInstance(this);
				mc.setScreen(mods);
				return;
			}
		} catch (Throwable ignored) {
			// fall through to the Fable GUI
		}
		if (FableClient.CLICK_GUI != null) {
			mc.setScreen(FableClient.CLICK_GUI.createScreen());
		}
	}

	// ------------------------------------------------------------ NanoVG drawing

	public void drawNano() {
		Transform t = computeTransform();
		this.mouseX = (float) toDesignX(this.lastMouseGuiX, t);
		this.mouseY = (float) toDesignY(this.lastMouseGuiY, t);
		NanoUi ui = NanoUi.get();
		if (!ui.beginFrame(t.logicalW(), t.logicalH(), t.pixelRatio(), t.fbW(), t.fbH())) {
			return;
		}
		try {
			ThemePalette.Palette P = ThemePalette.current();
			// Aspirin-style backdrop: solid warm-dark theme background
			// (the original cover texture is not in the old source zip)
			// with a heavier scrim toward the bottom.
			ui.rect(0.0f, 0.0f, t.logicalW(), t.logicalH(), P.bg());
			ui.save();
			ui.translate(t.offX(), t.offY());
			ui.scale(t.scale(), t.scale());

			for (int i = 0; i < 12; i++) {
				float bandY = DH * 0.55f + (DH * 0.45f / 12.0f) * i;
				int alpha = 24 + i * 14;
				ui.rect(0.0f, bandY, DW, DH * 0.45f / 12.0f + 1.0f, (alpha << 24) | (P.bg() & 0x00FFFFFF));
			}
			// Faint distant shapes in theme panel tones.
			ui.circle(260.0f, 760.0f, 320.0f, ThemePalette.withAlpha(P.panel(), 60));
			ui.circle(1320.0f, 800.0f, 360.0f, ThemePalette.withAlpha(P.panel(), 60));

			// Top-centre version line.
			ui.textMid(NanoUi.monoFont(), 15.0f, DW / 2.0f, 24.0f,
				"MINECRAFT 1.21.11 | FABRIC 1.21.11", P.creamDim(), NanoUi.ALIGN_CENTER);

			// Emblem: double ring with horizon line (Aspirin mark).
			float emblemCx = DW / 2.0f;
			float emblemCy = 208.0f;
			float emblemR = 46.0f;
			ui.circle(emblemCx, emblemCy, emblemR, ThemePalette.withAlpha(P.cream(), 28));
			ui.circleOutline(emblemCx, emblemCy, emblemR, 2.4f, P.cream());
			float innerR = Math.max(10.0f, emblemR - 12.0f);
			ui.circleOutline(emblemCx, emblemCy, innerR, 1.8f, ThemePalette.withAlpha(P.cream(), 140));
			float half = emblemR * 0.72f;
			ui.line(emblemCx - half, emblemCy, emblemCx + half, emblemCy, 2.2f,
				ThemePalette.withAlpha(P.cream(), 230));

			// Spaced wordmark + tagline (Aspirin's title treatment).
			ui.textMid(NanoUi.monoBoldFont(), 84.0f, DW / 2.0f, 318.0f, "F A B L E", P.cream(), NanoUi.ALIGN_CENTER);
			ui.textMid(NanoUi.monoFont(), 21.0f, DW / 2.0f, 374.0f,
				"Just what the doctor ordered.", P.creamDim(), NanoUi.ALIGN_CENTER);

			String[] labels = {"Singleplayer", "Multiplayer", "Mods"};
			for (int i = 0; i < labels.length; i++) {
				float by = BTN_Y0 + i * (BTN_H + BTN_GAP);
				boolean hover = inside(this.mouseX, this.mouseY, BTN_X, by, BTN_W, BTN_H);
				ui.roundedRect(BTN_X, by, BTN_W, BTN_H, 10.0f, hover ? P.panelHover() : P.panel());
				ui.roundedRectOutline(BTN_X, by, BTN_W, BTN_H, 10.0f, 1.5f, hover ? P.creamDim() : P.line());
				ui.textMid(NanoUi.monoFont(), 20.0f, DW / 2.0f, by + BTN_H / 2.0f + 1.0f,
					labels[i], hover ? P.text() : P.muted(), NanoUi.ALIGN_CENTER);
			}

			// Bottom-left version, bottom-centre quit, bottom-right options gear.
			ui.textMid(NanoUi.monoFont(), 15.0f, 22.0f, DH - 24.0f,
				"Fable 0.4.0", P.dim(), NanoUi.ALIGN_LEFT);

			float closeSize = 36.0f;
			float closeX = DW / 2.0f - closeSize / 2.0f;
			float closeY = DH - 64.0f;
			boolean hoverClose = inside(this.mouseX, this.mouseY, closeX, closeY, closeSize, closeSize);
			ui.roundedRect(closeX, closeY, closeSize, closeSize, 8.0f, hoverClose ? P.panelHover() : P.panel());
			ui.roundedRectOutline(closeX, closeY, closeSize, closeSize, 8.0f, 1.5f, P.line());
			int closeColor = hoverClose ? P.text() : P.muted();
			ui.line(closeX + 11.0f, closeY + 11.0f, closeX + 25.0f, closeY + 25.0f, 2.6f, closeColor);
			ui.line(closeX + 25.0f, closeY + 11.0f, closeX + 11.0f, closeY + 25.0f, 2.6f, closeColor);

			float gearX = DW - 54.0f;
			float gearY = DH - 46.0f;
			boolean hoverGear = inside(this.mouseX, this.mouseY, gearX - 19.0f, gearY - 19.0f, 38.0f, 38.0f);
			ui.circle(gearX, gearY, 19.0f, hoverGear ? P.panelHover() : P.panel());
			ui.circleOutline(gearX, gearY, 19.0f, 1.5f, hoverGear ? P.creamDim() : P.line());
			drawGear(ui, gearX, gearY, hoverGear ? P.text() : P.muted());

			ui.restore();
		} finally {
			ui.endFrame();
		}
	}

	private void drawGear(NanoUi ui, float cx, float cy, int color) {
		ui.circleOutline(cx, cy, 5.5f, 1.8f, color);
		for (int i = 0; i < 6; i++) {
			double a = i * Math.PI / 3.0;
			ui.line(cx + (float) Math.cos(a) * 8.0f, cy + (float) Math.sin(a) * 8.0f,
				cx + (float) Math.cos(a) * 12.0f, cy + (float) Math.sin(a) * 12.0f, 1.8f, color);
		}
	}

	// ------------------------------------------------------------ GuiGraphics fallback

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

	private void fbTextCentered(GuiGraphics g, Transform t, float dcx, float dy, String s, int color) {
		int w = this.font.width(s);
		int x = (int) (fbX(dcx, t) - w / 2.0f);
		g.drawString(this.font, s, x, (int) fbY(dy, t), color, false);
	}

	private void drawFallback(GuiGraphics g) {
		Transform t = computeTransform();
		ThemePalette.Palette P = ThemePalette.current();
		g.fill(0, 0, this.width, this.height, P.bg());

		fbTextCentered(g, t, DW / 2.0f, 16.0f, "MINECRAFT 1.21.11 | FABRIC 1.21.11", P.creamDim());
		fbTextCentered(g, t, DW / 2.0f, 292.0f, "F A B L E", P.cream());
		fbTextCentered(g, t, DW / 2.0f, 348.0f, "Just what the doctor ordered.", P.creamDim());

		String[] labels = {"Singleplayer", "Multiplayer", "Mods"};
		for (int i = 0; i < labels.length; i++) {
			float by = BTN_Y0 + i * (BTN_H + BTN_GAP);
			fbRect(g, t, BTN_X, by, BTN_W, BTN_H, P.line());
			fbRect(g, t, BTN_X + 2.0f, by + 2.0f, BTN_W - 4.0f, BTN_H - 4.0f, P.panelHover());
			fbTextCentered(g, t, DW / 2.0f, by + 18.0f, labels[i], P.text());
		}

		g.drawString(this.font, "Fable 0.4.0", (int) fbX(22.0f, t), (int) fbY(DH - 30.0f, t), P.dim(), false);
		float closeSize = 36.0f;
		fbRect(g, t, DW / 2.0f - closeSize / 2.0f, DH - 64.0f, closeSize, closeSize, P.panel());
		fbTextCentered(g, t, DW / 2.0f, DH - 64.0f + 13.0f, "X", P.muted());
		fbTextCentered(g, t, DW - 54.0f, DH - 58.0f, "*", P.muted());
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

	private static boolean inside(double mx, double my, float x, float y, float w, float h) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
	}
}
