package dev.fable.client.mixin;

import dev.fable.client.FableClient;
import dev.fable.client.modules.render.AntiBlind;
import dev.fable.client.modules.render.Fullbright;
import dev.fable.client.modules.render.NoHurtCam;
import dev.fable.client.modules.render.Zoom;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.LivingEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
   @Inject(at = @At("HEAD"), method = "getNightVisionStrength(Lnet/minecraft/entity/LivingEntity;F)F", cancellable = true)
   private static void onGetNightVisionStrength(LivingEntity entity, float tickDelta, CallbackInfoReturnable<Float> cir) {
      Fullbright fullbright = (Fullbright)FableClient.MODULES.getByName("Fullbright");
      float strength;
      if (fullbright != null && (strength = fullbright.getNightVisionStrength()) >= 0.0F) {
         cir.setReturnValue(strength);
      }
   }

   // 1.21.11: getFov returns float (was double on 1.21), single RETURN — descriptor
   // pinned to the new shape so the AP maps it cleanly.
   @Inject(at = @At("RETURN"), method = "getFov(Lnet/minecraft/client/render/Camera;FZ)F", cancellable = true, require = 0)
   private void onGetFov(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Float> cir) {
      Zoom zoom = (Zoom)FableClient.MODULES.getByName("Zoom");
      if (zoom != null && zoom.isEnabled()) {
         cir.setReturnValue((float)((double)cir.getReturnValue().floatValue() / zoom.getCurrentFactor(tickDelta)));
      }
   }

   @Inject(at = @At("HEAD"), method = "tiltViewWhenHurt(Lnet/minecraft/client/util/math/MatrixStack;F)V", cancellable = true)
   private void fable$noHurtCam(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
      if (NoHurtCam.shouldCancelHurtCam()) {
         ci.cancel();
      }
   }

   @Inject(at = @At("HEAD"), method = "bobView(Lnet/minecraft/client/util/math/MatrixStack;F)V", cancellable = true, require = 0)
   private void fable$antiBlind_nausea(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
      AntiBlind ab = AntiBlind.get();
      if (ab != null && ab.shouldCancelNausea() && FableClient.MC.player != null && FableClient.MC.player.hasStatusEffect(StatusEffects.NAUSEA)) {
         ci.cancel();
      }
   }
}
