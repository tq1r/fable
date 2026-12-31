package dev.fable.client;

import com.mojang.blaze3d.platform.InputConstants;

import dev.fable.Fable;
import dev.fable.client.gui.FableScreen;

import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;

import org.lwjgl.glfw.GLFW;

/**
 * Fable client entrypoint: registers the Right Shift GUI keybind and opens
 * {@link FableScreen} from the client tick. Closing while the screen is open
 * is handled by the screen itself (Right Shift/Esc/X); the tick handler only
 * opens, and drains clicks while the screen is open so a close press cannot
 * immediately reopen it. The bind is rebindable in Options > Controls.
 */
public class FableClient implements ClientModInitializer {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
		Identifier.fromNamespaceAndPath(Fable.MOD_ID, "general"));

	private static FableClient instance;

	private KeyMapping openGuiKey;

	/** Clears any queued open-GUI clicks (called by the screen on Right Shift close). */
	public static void drainOpenKey() {
		if (instance != null && instance.openGuiKey != null) {
			while (instance.openGuiKey.consumeClick()) {
				// drain
			}
		}
	}

	@Override
	public void onInitializeClient() {
		instance = this;
		this.openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.fable.open_gui",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_RIGHT_SHIFT,
			CATEGORY));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (this.openGuiKey.consumeClick()) {
				if (client.screen == null) {
					client.setScreen(new FableScreen());
				}
				// else: FableScreen handles Right Shift close itself.
			}
		});

		Fable.LOGGER.info("[Fable] client initialized — press Right Shift for the GUI.");
	}
}
