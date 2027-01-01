package dev.fable.client.mixin;

import dev.fable.client.FableClient;
import dev.fable.client.event.GuiRenderListener;
import dev.fable.client.module.Module;
import dev.fable.client.modules.render.AntiBlind;
import dev.fable.client.modules.render.NoVignette;
import net.minecraft.entity.Entity;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
   @Inject(at = @At("TAIL"), method = "render(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V")
   private void fable$renderHud(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
      float tickDelta = tickCounter.getTickProgress(true);
      new GuiRenderListener.GuiRenderEvent(context, tickDelta).fire(FableClient.EVENTS);
   }

   @Inject(at = @At("HEAD"), method = "renderMiscOverlays", cancellable = true, require = 0)
   private void fable$noFireOverlay(CallbackInfo ci) {
      Module m = FableClient.MODULES.getByName("NoFireOverlay");
      if (m != null && m.isEnabled()) {
         ci.cancel();
      }
   }

   @Inject(at = @At("HEAD"), method = "renderPortalOverlay", cancellable = true, require = 0)
   private void fable$antiBlind_portal(CallbackInfo ci) {
      AntiBlind ab = AntiBlind.get();
      if (ab != null && ab.isEnabled() && ab.shouldCancelBlindness()) {
         ci.cancel();
      }
   }

   @Inject(at = @At("HEAD"), method = "renderVignetteOverlay(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/entity/Entity;)V", cancellable = true, require = 0)
   private void fable$noVignette(DrawContext context, Entity entity, CallbackInfo ci) {
      if (NoVignette.shouldCancelVignette()) {
         ci.cancel();
      }
   }
}
