package dev.fable.client;

import dev.fable.Fable;
import dev.fable.client.gui.ClickGui;
import dev.fable.client.gui.ClickGuiScreen;
import dev.fable.client.gui.HudEditor;
import dev.fable.client.license.LicenseManager;
import dev.fable.client.module.ModuleManager;
import dev.fable.client.stats.StatsTracker;
import dev.fable.client.toast.ToastManager;
import dev.fable.client.util.Config;
import dev.fable.client.util.FpsCounter;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import org.apache.logging.log4j.Logger;
import org.lwjgl.glfw.GLFW;

/**
 * Fable client entrypoint. Owns the global singletons the ported GUI/module
 * code hangs off of (MODULES, CONFIG, CLICK_GUI, TOASTS, LICENSE, FPS, STATS)
 * and feeds keyboard state into {@link ModuleManager#onKeyPress} by polling
 * GLFW once per client tick (edge-detected), so module keybinds, the GUI key
 * (Right Shift, 344) and the HUD edit key (F8, 297) all work without a
 * keyboard mixin.
 */
public class FableClient implements ClientModInitializer {
	public static final Logger LOGGER = Fable.LOGGER;
	public static final Minecraft MC = Minecraft.getInstance();
	public static final String VERSION = "0.5.0";

	public static String MODID = Fable.MOD_ID;

	public static ModuleManager MODULES;
	public static Config CONFIG;
	public static ToastManager TOASTS;
	public static LicenseManager LICENSE;
	public static FpsCounter FPS;
	public static StatsTracker STATS;
	public static ClickGui CLICK_GUI;

	/** Reserved global key for the HUD editor screen (F8). Mutable like the reference client. */
	public static int HUD_EDIT_KEY = 297;
	private static final int GUI_KEY = 344; // GLFW_KEY_RIGHT_SHIFT

	public static int getGuiKey() {
		return GUI_KEY;
	}

	public static int getHudEditKey() {
		return HUD_EDIT_KEY;
	}

	public static boolean isGuiOpen() {
		return MC.screen instanceof ClickGuiScreen;
	}

	public static void openGui() {
		if (MC.screen == null) {
			MC.setScreen(CLICK_GUI.createScreen());
		}
	}

	public static void closeGui() {
		CLICK_GUI.requestClose();
	}

	// Previous GLFW key states for edge detection (keys 0..511).
	private final boolean[] prevKeyDown = new boolean[512];

	@Override
	public void onInitializeClient() {
		MODULES = new ModuleManager();
		MODULES.registerModules();
		CONFIG = new Config();
		CLICK_GUI = new ClickGui();
		TOASTS = new ToastManager();
		LICENSE = LicenseManager.get();
		LICENSE.init();
		FPS = new FpsCounter();
		STATS = StatsTracker.INSTANCE;
		CONFIG.load();
		ClickGui.reloadTheme();

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			this.pollKeys();
			FPS.tick();
			TOASTS.update();
			CONFIG.tick();
			LICENSE.tick();
			MODULES.onUpdate();
			STATS.onUpdate();
			HudEditor.startFrame();
		});

		LOGGER.info("[Fable] client initialized — press Right Shift for the GUI.");
	}

	/**
	 * Edge-detect every GLFW key once per tick and forward transitions to
	 * ModuleManager (action 1 = press, 0 = release). Skipped while an
	 * unrelated screen (chat, inventory, ...) is open so typing never toggles
	 * modules; the ClickGuiScreen handles its own keys, and ModuleManager
	 * guards module execution while the GUI is open.
	 */
	private void pollKeys() {
		if (MC.getWindow() == null) {
			return;
		}
		long window = MC.getWindow().handle();
		boolean suppress = MC.screen != null && !(MC.screen instanceof ClickGuiScreen);
		for (int key = 32; key < 512 && key <= GLFW.GLFW_KEY_LAST; key++) {
			boolean down = GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
			if (down == this.prevKeyDown[key]) {
				continue;
			}
			this.prevKeyDown[key] = down;
			if (suppress) {
				continue;
			}
			try {
				MODULES.onKeyPress(key, down ? 1 : 0);
			} catch (Throwable t) {
				LOGGER.error("[Fable] onKeyPress failed for key {}", key, t);
			}
		}
	}
}
