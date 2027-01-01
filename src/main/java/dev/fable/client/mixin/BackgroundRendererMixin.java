package dev.fable.client.mixin;

import dev.fable.client.FableClient;
import dev.fable.client.modules.render.AntiBlind;
import dev.fable.client.modules.render.NoFog;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public class BackgroundRendererMixin {
   @Inject(
      at = @At("RETURN"),
      method = "applyFog(Lnet/minecraft/client/render/Camera;ILnet/minecraft/client/render/RenderTickCounter;FLnet/minecraft/client/world/ClientWorld;)Lorg/joml/Vector4f;",
      cancellable = true,
      require = 0
   )
   private void fable$noFog(Camera camera, int fogType, RenderTickCounter tickCounter, float viewDistance, ClientWorld world, CallbackInfoReturnable<Vector4f> cir) {
      NoFog noFog = (NoFog)FableClient.MODULES.getByName("NoFog");
      boolean clear = false;
      if (noFog != null && noFog.isEnabled()) {
         CameraSubmersionType submersion = camera.getSubmersionType();
         if (submersion == CameraSubmersionType.WATER) {
            clear = noFog.isWaterCleared();
         } else if (submersion == CameraSubmersionType.LAVA) {
            clear = noFog.isLavaCleared();
         } else if (submersion == CameraSubmersionType.POWDER_SNOW) {
            clear = noFog.isPowderSnowCleared();
         } else if (submersion == CameraSubmersionType.NONE) {
            clear = noFog.isBlindnessCleared();
         }
      }

      if (clear) {
         cir.setReturnValue(new Vector4f(0.0F, 0.0F, 0.0F, 0.0F));
      } else {
         AntiBlind ab = AntiBlind.get();
         if (ab != null && (ab.shouldCancelBlindness() || ab.shouldCancelDarkness())) {
            Vector4f vanilla = cir.getReturnValue();
            if (vanilla != null && vanilla.w > 0.7F && vanilla.x < 0.2F && vanilla.y < 0.2F && vanilla.z < 0.2F) {
               cir.setReturnValue(new Vector4f(0.0F, 0.0F, 0.0F, 0.0F));
            }
         }
      }
   }
}
