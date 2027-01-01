package dev.fable.client.mixin;

import dev.fable.client.FableClient;
import dev.fable.client.modules.render.Freecam;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
   @Shadow
   private boolean thirdPerson;

   @Shadow
   protected abstract void setPos(double var1, double var3, double var5);

   @Shadow
   protected abstract void setRotation(float var1, float var2);

   @Inject(method = "update", at = @At("TAIL"))
   private void fable$freecamCamera(CallbackInfo ci) {
      Freecam freecam = Freecam.get();
      if (freecam != null && freecam.isActive()) {
         float partialTicks = FableClient.MC.getRenderTickCounter().getTickProgress(true);
         this.setPos(freecam.getRenderX(partialTicks), freecam.getRenderY(partialTicks), freecam.getRenderZ(partialTicks));
         this.setRotation(freecam.getRenderYaw(partialTicks), freecam.getRenderPitch(partialTicks));
         this.thirdPerson = freecam.shouldShowBody();
      }
   }
}
