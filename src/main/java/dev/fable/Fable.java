package dev.fable;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fable entrypoint (common).
 *
 * <p>Test-skeleton build: proves the Fabric 1.21.11 toolchain and Actions
 * pipeline load in-game. Modules, the Right Shift GUI, profiles, friends
 * and waypoints land next — see {@code docs/DESIGN.md}.</p>
 */
public class Fable implements ModInitializer {
	public static final String MOD_ID = "fable";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.
		LOGGER.info("[Fable] test build loaded — GUI and modules coming next.");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
