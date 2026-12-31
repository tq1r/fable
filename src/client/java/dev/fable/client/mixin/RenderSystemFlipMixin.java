package dev.fable.client.mixin;

import dev.fable.client.gui.nano.NanoHook;

import com.mojang.blaze3d.systems.RenderSystem;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fallback draw hook at the start of {@code RenderSystem.flipFrame}
 * (which normally calls {@code Window.swapBuffers} immediately after, so
 * {@link NanoHook} de-duplicates the two hooks per frame).
 */
@Mixin(RenderSystem.class)
public class RenderSystemFlipMixin {
	@Inject(method = "flipFrame", at = @At("HEAD"))
	private void fable$beforeFlip(CallbackInfo ci) {
		NanoHook.onFlipFrame();
	}
}
