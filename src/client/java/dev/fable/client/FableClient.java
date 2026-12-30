package dev.fable.client;

import dev.fable.Fable;

import net.fabricmc.api.ClientModInitializer;

/**
 * Fable client entrypoint. The Right Shift GUI (docs/DESIGN.md §3) hooks in
 * here once it is built; for the test-skeleton jar this only logs.
 */
public class FableClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// This entrypoint is suitable for setting up client-specific logic, such as rendering.
		Fable.LOGGER.info("[Fable] client initialized.");
	}
}
