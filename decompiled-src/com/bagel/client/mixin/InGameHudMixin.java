package com.bagel.client.mixin;

import com.bagel.client.BagelClient;
import com.bagel.client.event.GuiRenderListener;
import com.bagel.client.module.Module;
import com.bagel.client.modules.render.AntiBlind;
import com.bagel.client.modules.render.NoVignette;
import net.minecraft.class_1297;
import net.minecraft.class_329;
import net.minecraft.class_332;
import net.minecraft.class_9779;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(class_329.class)
public class InGameHudMixin {
   @Inject(at = @At("TAIL"), method = "method_1753(Lnet/minecraft/class_332;Lnet/minecraft/class_9779;)V")
   private void bagel$renderHud(class_332 context, class_9779 tickCounter, CallbackInfo ci) {
      float tickDelta = tickCounter.method_60637(true);
      new GuiRenderListener.GuiRenderEvent(context, tickDelta).fire(BagelClient.EVENTS);
   }

   @Inject(at = @At("HEAD"), method = "method_55798", cancellable = true, require = 0)
   private void bagel$noFireOverlay(CallbackInfo ci) {
      Module m = BagelClient.MODULES.getByName("NoFireOverlay");
      if (m != null && m.isEnabled()) {
         ci.cancel();
      }
   }

   @Inject(at = @At("HEAD"), method = "method_1746", cancellable = true, require = 0)
   private void bagel$antiBlind_portal(CallbackInfo ci) {
      AntiBlind ab = AntiBlind.get();
      if (ab != null && ab.isEnabled() && ab.shouldCancelBlindness()) {
         ci.cancel();
      }
   }

   @Inject(at = @At("HEAD"), method = "method_1735(Lnet/minecraft/class_332;Lnet/minecraft/class_1297;)V", cancellable = true, require = 0)
   private void bagel$noVignette(class_332 context, class_1297 entity, CallbackInfo ci) {
      if (NoVignette.shouldCancelVignette()) {
         ci.cancel();
      }
   }
}
