package dev.fable.client.mixin;

import dev.fable.client.FableClient;
import dev.fable.client.modules.render.AntiBlind;
import dev.fable.client.modules.render.NoFog;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.Camera;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.BackgroundRenderer.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BackgroundRenderer.class)
public class BackgroundRendererMixin {
   @Inject(at = @At("HEAD"), method = "applyFog(Lnet/minecraft/client/render/Camera;Lnet/minecraft/client/render/BackgroundRenderer$FogType;FZF)V")
   private static void onApplyFog(Camera camera, FogType fogType, float viewDistance, boolean thickFog, float tickDelta, CallbackInfo ci) {
      NoFog noFog = (NoFog)FableClient.MODULES.getByName("NoFog");
      CameraSubmersionType submersion2;
      if (noFog != null
         && noFog.isEnabled()
         && (
            (submersion2 = camera.getSubmersionType()) == CameraSubmersionType.WATER
               ? noFog.isWaterCleared()
               : (
                  submersion2 == CameraSubmersionType.LAVA
                     ? noFog.isLavaCleared()
                     : (
                        submersion2 == CameraSubmersionType.POWDER_SNOW
                           ? noFog.isPowderSnowCleared()
                           : (submersion2 != CameraSubmersionType.NONE ? false : noFog.isBlindnessCleared())
                     )
               )
         )) {
         RenderSystem.setShaderFogColor(0.0F, 0.0F, 0.0F, 0.0F);
      } else {
         AntiBlind ab = AntiBlind.get();
         if (ab != null && (ab.shouldCancelBlindness() || ab.shouldCancelDarkness()) && camera.getSubmersionType() == CameraSubmersionType.NONE && thickFog) {
            RenderSystem.setShaderFogColor(0.0F, 0.0F, 0.0F, 0.0F);
         }
      }
   }
}
