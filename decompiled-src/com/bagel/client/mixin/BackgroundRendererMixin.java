package com.bagel.client.mixin;

import com.bagel.client.BagelClient;
import com.bagel.client.modules.render.AntiBlind;
import com.bagel.client.modules.render.NoFog;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.BackgroundRenderer.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BackgroundRenderer.class)
public class BackgroundRendererMixin {
   @Inject(at = @At("HEAD"), method = "method_3211(Lnet/minecraft/class_4184;Lnet/minecraft/class_758$class_4596;FZF)V")
   private static void onApplyFog(Camera camera, FogType fogType, float viewDistance, boolean thickFog, float tickDelta, CallbackInfo ci) {
      NoFog noFog = (NoFog)BagelClient.MODULES.getByName("NoFog");
      CameraSubmersionType submersion2;
      if (noFog != null
         && noFog.isEnabled()
         && (
            (submersion2 = camera.method_19334()) == CameraSubmersionType.field_27886
               ? noFog.isWaterCleared()
               : (
                  submersion2 == CameraSubmersionType.field_27885
                     ? noFog.isLavaCleared()
                     : (
                        submersion2 == CameraSubmersionType.field_27887
                           ? noFog.isPowderSnowCleared()
                           : (submersion2 != CameraSubmersionType.field_27888 ? false : noFog.isBlindnessCleared())
                     )
               )
         )) {
         RenderSystem.setShaderFogColor(0.0F, 0.0F, 0.0F, 0.0F);
      } else {
         AntiBlind ab = AntiBlind.get();
         if (ab != null && (ab.shouldCancelBlindness() || ab.shouldCancelDarkness()) && camera.method_19334() == CameraSubmersionType.field_27888 && thickFog) {
            RenderSystem.setShaderFogColor(0.0F, 0.0F, 0.0F, 0.0F);
         }
      }
   }
}
