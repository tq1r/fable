package dev.fable.client.gui;

import dev.fable.client.gui.nano.NanoHook;
import dev.fable.client.gui.nano.NanoUi;

import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Fable's custom main menu (reference: the Goobaa-style title screen):
 * centred logo tile + wordmark over the vanilla panorama background,
 * glass Singleplayer / Multiplayer / Mods buttons, version line at the
 * bottom-left, a red close (quit) button bottom-centre and a small
 * options gear bottom-right. Rendered with NanoVG when available, with
 * the same GuiGraphics fallback as {@link FableScreen} otherwise (e.g.
 * Vulkan backend). Installed by MinecraftTitleMixin, which redirects
 * every vanilla TitleScreen here.
 */
public class FableTitleScreen extends TitleScreen {
	private static final float DW = 1560.0f;
	private static final float DH = 860.0f;

	private static final int COLOR_SALMON = 0xFFE88A7C;
	private static final int COLOR_WHITE = 0xFFFFFFFF;
	private static final int COLOR_RED = 0xFFFF6B6B;

	private static final float BTN_W = 360.0f;
	private static final float BTN_H = 46.0f;
	private static final float BTN_X = DW / 2.0f - BTN_W / 2.0f;
	private static final float BTN_Y0 = 430.0f;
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
		// Vanilla panorama background (TitleScreen.renderBackground;
		// NanoVG/fallback draw over it).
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
				Screen mods = (Screen) cls.getConstructor(Screen.class).newInstance(this);
				mc.setScreen(mods);
				return;
			}
		} catch (Throwable ignored) {
			// fall through to the Fable GUI
		}
		mc.setScreen(new FableScreen());
	}

	// ------------------------------------------------------------ NanoVG drawing

	public void drawNano() {
		Transform t = computeTransform();
		this.mouseX = (float) toDesignX(this.lastMouseGuiX, t);
		this.mouseY = (float) toDesignY(this.lastMouseGuiY, t);
		NanoUi ui = NanoUi.get();
		if (!ui.beginFrame(t.logicalW, t.logicalH, t.pixelRatio, t.fbW, t.fbH)) {
			return;
		}
		try {
			// Soft darkening over the vanilla panorama, heavier at the bottom.
			ui.rect(0.0f, 0.0f, t.logicalW, t.logicalH, 0x400A0E14);
			ui.save();
			ui.translate(t.offX, t.offY);
			ui.scale(t.scale, t.scale);

			for (int i = 0; i < 12; i++) {
				float bandY = DH * 0.55f + (DH * 0.45f / 12.0f) * i;
				int alpha = 36 + i * 16;
				ui.rect(0.0f, bandY, DW, DH * 0.45f / 12.0f + 1.0f, (alpha << 24) | 0x05070C);
			}
			// Distant soft shapes + a pale glow, echoing a blurred scenic backdrop.
			ui.circle(300.0f, 760.0f, 340.0f, 0x380A0E14);
			ui.circle(1280.0f, 800.0f, 380.0f, 0x380A0E14);
			ui.circle(1180.0f, 180.0f, 90.0f, 0x18FFFFFF);
			ui.circle(1180.0f, 180.0f, 44.0f, 0x26FFFFFF);

			// Top-centre version line.
			ui.textMid(NanoUi.FONT_REGULAR, 14.0f, DW / 2.0f, 20.0f,
				"Minecraft 1.21.11 | Fabric 1.21.11", 0xCCFFFFFF, NanoUi.ALIGN_CENTER);

			// Logo tile with F + spark.
			float tileSize = 92.0f;
			float tileX = DW / 2.0f - tileSize / 2.0f;
			float tileY = 168.0f;
			ui.roundedRect(tileX, tileY, tileSize, tileSize, 22.0f, 0xFFF2F3F7);
			ui.textMid(NanoUi.FONT_SEMIBOLD, 52.0f, DW / 2.0f, tileY + tileSize / 2.0f + 2.0f,
				"F", 0xFF22242F, NanoUi.ALIGN_CENTER);
			float sparkX = tileX + tileSize - 6.0f;
			float sparkY = tileY - 2.0f;
			ui.polygon(new float[]{
				sparkX, sparkY - 11.0f,
				sparkX + 6.0f, sparkY,
				sparkX, sparkY + 11.0f,
				sparkX - 6.0f, sparkY
			}, COLOR_SALMON);

			ui.textMid(NanoUi.FONT_SEMIBOLD, 46.0f, DW / 2.0f, 312.0f, "FABLE CLIENT", COLOR_WHITE, NanoUi.ALIGN_CENTER);

			String[] labels = {"Singleplayer", "Multiplayer", "Mods"};
			for (int i = 0; i < labels.length; i++) {
				float by = BTN_Y0 + i * (BTN_H + BTN_GAP);
				boolean hover = inside(this.mouseX, this.mouseY, BTN_X, by, BTN_W, BTN_H);
				ui.roundedRect(BTN_X, by, BTN_W, BTN_H, 10.0f, hover ? 0x40FFFFFF : 0x24FFFFFF);
				ui.roundedRectOutline(BTN_X, by, BTN_W, BTN_H, 10.0f, 1.0f, hover ? COLOR_SALMON : 0x45FFFFFF);
				ui.textMid(NanoUi.FONT_MEDIUM, 19.0f, DW / 2.0f, by + BTN_H / 2.0f + 1.0f,
					labels[i], COLOR_WHITE, NanoUi.ALIGN_CENTER);
			}

			// Bottom-left version, bottom-centre quit, bottom-right options gear.
			ui.textMid(NanoUi.FONT_REGULAR, 13.0f, 22.0f, DH - 24.0f,
				"Fable Client (0.3.1)", 0xBFFFFFFF, NanoUi.ALIGN_LEFT);

			float closeSize = 36.0f;
			float closeX = DW / 2.0f - closeSize / 2.0f;
			float closeY = DH - 64.0f;
			boolean hoverClose = inside(this.mouseX, this.mouseY, closeX, closeY, closeSize, closeSize);
			ui.roundedRect(closeX, closeY, closeSize, closeSize, 8.0f, hoverClose ? 0xFF6E2A30 : 0xFF3A2226);
			ui.line(closeX + 11.0f, closeY + 11.0f, closeX + 25.0f, closeY + 25.0f, 2.6f, COLOR_RED);
			ui.line(closeX + 25.0f, closeY + 11.0f, closeX + 11.0f, closeY + 25.0f, 2.6f, COLOR_RED);

			float gearX = DW - 54.0f;
			float gearY = DH - 46.0f;
			boolean hoverGear = inside(this.mouseX, this.mouseY, gearX - 19.0f, gearY - 19.0f, 38.0f, 38.0f);
			ui.circle(gearX, gearY, 19.0f, hoverGear ? 0x40FFFFFF : 0x24FFFFFF);
			ui.circleOutline(gearX, gearY, 19.0f, 1.0f, hoverGear ? COLOR_SALMON : 0x45FFFFFF);
			drawGear(ui, gearX, gearY, COLOR_WHITE);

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
		g.fill(0, 0, this.width, this.height, 0x400A0E14);

		float tileSize = 92.0f;
		fbRect(g, t, DW / 2.0f - tileSize / 2.0f, 168.0f, tileSize, tileSize, 0xFFF2F3F7);
		fbTextCentered(g, t, DW / 2.0f, 168.0f + 40.0f, "F", 0xFF22242F);
		fbTextCentered(g, t, DW / 2.0f, 292.0f, "FABLE CLIENT", COLOR_WHITE);
		fbTextCentered(g, t, DW / 2.0f, 16.0f, "Minecraft 1.21.11 | Fabric 1.21.11", 0xCCFFFFFF);

		String[] labels = {"Singleplayer", "Multiplayer", "Mods"};
		for (int i = 0; i < labels.length; i++) {
			float by = BTN_Y0 + i * (BTN_H + BTN_GAP);
			fbRect(g, t, BTN_X, by, BTN_W, BTN_H, 0x24FFFFFF);
			fbTextCentered(g, t, DW / 2.0f, by + 18.0f, labels[i], COLOR_WHITE);
		}

		g.drawString(this.font, "Fable Client (0.3.1)", (int) fbX(22.0f, t), (int) fbY(DH - 30.0f, t), 0xBFFFFFFF, false);
		float closeSize = 36.0f;
		fbRect(g, t, DW / 2.0f - closeSize / 2.0f, DH - 64.0f, closeSize, closeSize, 0xFF3A2226);
		fbTextCentered(g, t, DW / 2.0f, DH - 64.0f + 13.0f, "X", COLOR_RED);
		fbTextCentered(g, t, DW - 54.0f, DH - 58.0f, "*", COLOR_WHITE);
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
