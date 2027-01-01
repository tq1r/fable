package com.bagel.client.mixin;

import com.bagel.client.BagelClient;
import com.bagel.client.modules.render.GeodeChecker;
import com.bagel.client.modules.render.SuspiciousChunks;
import java.util.List;
import net.minecraft.class_2672;
import net.minecraft.class_634;
import net.minecraft.class_6606;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(class_634.class)
public class LightDataMixin {
   @Inject(at = @At("HEAD"), method = "method_11128", cancellable = false, require = 0)
   private void bagel$captureLightData(class_2672 packet, CallbackInfo ci) {
      try {
         class_6606 lightData = packet.method_38599();
         if (lightData == null) {
            return;
         }

         int cx = packet.method_11523();
         int cz = packet.method_11524();
         List<byte[]> blockNibbles = lightData.method_38610();
         SuspiciousChunks sus = (SuspiciousChunks)BagelClient.MODULES.getByName("Suspicious Chunks");
         if (sus != null) {
            sus.onLightDataReceived(cx, cz, blockNibbles);
         }

         GeodeChecker gc = GeodeChecker.get();
         if (gc != null) {
            gc.onLightDataReceived(
               cx,
               cz,
               lightData.method_38608(),
               lightData.method_38609(),
               blockNibbles,
               lightData.method_38601(),
               lightData.method_38604(),
               lightData.method_38606()
            );
         }
      } catch (Throwable var9) {
      }
   }
}
