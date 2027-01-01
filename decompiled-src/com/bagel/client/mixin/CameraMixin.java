package com.bagel.client.mixin;

import com.bagel.client.BagelClient;
import com.bagel.client.modules.render.Freecam;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
   @Shadow
   private boolean field_18719;

   @Shadow
   protected abstract void method_19327(double var1, double var3, double var5);

   @Shadow
   protected abstract void method_19325(float var1, float var2);

   @Inject(method = "method_19321", at = @At("TAIL"))
   private void bagel$freecamCamera(CallbackInfo ci) {
      Freecam freecam = Freecam.get();
      if (freecam != null && freecam.isActive()) {
         float partialTicks = BagelClient.MC.method_60646().method_60637(true);
         this.method_19327(freecam.getRenderX(partialTicks), freecam.getRenderY(partialTicks), freecam.getRenderZ(partialTicks));
         this.method_19325(freecam.getRenderYaw(partialTicks), freecam.getRenderPitch(partialTicks));
         this.field_18719 = freecam.shouldShowBody();
      }
   }
}
