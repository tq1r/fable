package dev.fable.client.mixin;

import dev.fable.client.gui.nano.NanoHook;

import com.mojang.blaze3d.platform.Window;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws the NanoVG GUI into the default framebuffer right before it is
 * presented. Optional (required=false in the mixin config): if the target
 * moves in a future version the game still starts and the flip-frame hook
 * is the fallback — and vice versa. See {@link NanoHook}.
 */
@Mixin(Window.class)
public class WindowSwapMixin {
	@Inject(method = "swapBuffers", at = @At("HEAD"))
	private void fable$beforeSwap(CallbackInfo ci) {
		NanoHook.onSwapBuffers();
	}
}
