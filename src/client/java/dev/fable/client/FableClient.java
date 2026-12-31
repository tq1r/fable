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
 * Fable client entrypoint: registers the Right Shift GUI keybind and toggles
 * {@link FableScreen} from the client tick. Esc also closes the screen
 * (vanilla Screen behaviour); the bind is rebindable in Options > Controls.
 */
public class FableClient implements ClientModInitializer {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
		Identifier.fromNamespaceAndPath(Fable.MOD_ID, "general"));

	private KeyMapping openGuiKey;

	@Override
	public void onInitializeClient() {
		this.openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.fable.open_gui",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_RIGHT_SHIFT,
			CATEGORY));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (this.openGuiKey.consumeClick()) {
				if (client.currentScreen instanceof FableScreen) {
					client.setScreen(null);
				} else if (client.currentScreen == null) {
					client.setScreen(new FableScreen());
				}
			}
		});

		Fable.LOGGER.info("[Fable] client initialized — press Right Shift for the GUI.");
	}
}
