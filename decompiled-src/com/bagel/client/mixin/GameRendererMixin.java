package com.bagel.client.mixin;

import com.bagel.client.BagelClient;
import com.bagel.client.modules.render.AntiBlind;
import com.bagel.client.modules.render.Fullbright;
import com.bagel.client.modules.render.NoHurtCam;
import com.bagel.client.modules.render.Zoom;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
   @Inject(at = @At("HEAD"), method = "method_3174(Lnet/minecraft/class_1309;F)F", cancellable = true)
   private static void onGetNightVisionStrength(LivingEntity entity, float tickDelta, CallbackInfoReturnable<Float> cir) {
      Fullbright fullbright = (Fullbright)BagelClient.MODULES.getByName("Fullbright");
      float strength;
      if (fullbright != null && (strength = fullbright.getNightVisionStrength()) >= 0.0F) {
         cir.setReturnValue(strength);
      }
   }

   @Inject(at = @At(value = "RETURN", ordinal = 1), method = "method_3196(Lnet/minecraft/class_4184;FZ)D", cancellable = true)
   private void onGetFov(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Double> cir) {
      Zoom zoom = (Zoom)BagelClient.MODULES.getByName("Zoom");
      if (zoom != null && zoom.isZooming()) {
         cir.setReturnValue(cir.getReturnValueD() / zoom.getCurrentFactor(tickDelta));
      }
   }

   @Inject(at = @At("HEAD"), method = "method_3198(Lnet/minecraft/class_4587;F)V", cancellable = true)
   private void bagel$noHurtCam(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
      if (NoHurtCam.shouldCancelHurtCam()) {
         ci.cancel();
      }
   }

   @Inject(at = @At("HEAD"), method = "method_3186(Lnet/minecraft/class_4587;F)V", cancellable = true, require = 0)
   private void bagel$antiBlind_nausea(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
      AntiBlind ab = AntiBlind.get();
      if (ab != null && ab.shouldCancelNausea() && BagelClient.MC.field_1724 != null && BagelClient.MC.field_1724.method_6059(StatusEffects.field_5916)) {
         ci.cancel();
      }
   }
}
