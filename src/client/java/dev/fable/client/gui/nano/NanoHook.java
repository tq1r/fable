package dev.fable.client.gui.nano;

import dev.fable.Fable;
import dev.fable.client.gui.FableScreen;
import dev.fable.client.gui.FableTitleScreen;

import net.minecraft.client.Minecraft;

/**
 * Draw dispatch for the NanoVG GUI.
 *
 * <p>Since 1.21.6 the vanilla GUI is extracted during the frame and drawn
 * by the GUI renderer afterwards, so NanoVG (immediate OpenGL) must draw
 * after the whole frame is composited: mixins hook the front-buffer swap
 * ({@code Window.swapBuffers} / {@code RenderSystem.flipFrame}, whichever
 * applies — normally the first calls the second, so a per-frame counter
 * prevents drawing twice in one frame, which would double-apply alpha).</p>
 */
public final class NanoHook {
	private static int flipCounter;
	private static int drawnForFlip = -1;
	private static boolean flipHookSeen;
	private static boolean errorLogged;
	private static boolean hookLogged;
	private static long lastDrawMillis;

	private NanoHook() {
	}

	public static void onFlipFrame() {
		flipCounter++;
		flipHookSeen = true;
		draw();
		drawnForFlip = flipCounter;
	}

	public static void onSwapBuffers() {
		if (flipHookSeen && drawnForFlip == flipCounter) {
			return;
		}
		draw();
		drawnForFlip = flipCounter;
	}

	/** Last time the hook actually drew one of our screens (0 = never). */
	public static long lastDrawMillis() {
		return lastDrawMillis;
	}

	private static void draw() {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null) {
			return;
		}
		if (!hookLogged && (mc.screen instanceof FableScreen || mc.screen instanceof FableTitleScreen)) {
			hookLogged = true;
			Fable.LOGGER.info("[Fable] NanoVG draw hook fired (screen={}). "
				+ "If the GUI stays blank, look for the NanoVG unavailable/failed line above.",
				mc.screen.getClass().getSimpleName());
		}
		lastDrawMillis = System.currentTimeMillis();
		try {
			if (mc.screen instanceof FableScreen screen) {
				screen.drawNano();
			} else if (mc.screen instanceof FableTitleScreen title) {
				title.drawNano();
			}
		} catch (Throwable t) {
			if (!errorLogged) {
				errorLogged = true;
				Fable.LOGGER.error("[Fable] NanoVG GUI draw failed (logged once):", t);
			}
		}
	}
}
