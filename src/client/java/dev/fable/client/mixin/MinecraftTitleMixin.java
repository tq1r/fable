package dev.fable.client.mixin;

import dev.fable.client.gui.FableTitleScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Redirects every vanilla title screen to {@link FableTitleScreen}
 * (boot, disconnect-to-title, realms return, ...). FableTitleScreen is a
 * TitleScreen subclass, so the instanceof guard below lets the inner
 * {@code setScreen} call pass this hook untouched. Optional mixin: if the
 * target moves, vanilla title simply wins and the game behaves normally.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftTitleMixin {
	@Shadow
	public abstract void setScreen(Screen screen);

	@Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
	private void fable$redirectTitle(Screen screen, CallbackInfo ci) {
		if (screen instanceof TitleScreen && !(screen instanceof FableTitleScreen)) {
			this.setScreen(new FableTitleScreen());
			ci.cancel();
		}
	}
}
