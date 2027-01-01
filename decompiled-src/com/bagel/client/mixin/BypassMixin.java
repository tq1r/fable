package com.bagel.client.mixin;

import com.bagel.client.BagelClient;
import com.bagel.client.modules.render.Bypass;
import net.minecraft.class_1923;
import net.minecraft.class_2666;
import net.minecraft.class_634;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(class_634.class)
public class BypassMixin {
   @Inject(at = @At("HEAD"), method = "method_11107", cancellable = true, require = 0)
   private void bagel$bypassChunkUnload(class_2666 packet, CallbackInfo ci) {
      if (packet != null) {
         try {
            class_1923 pos = packet.comp_1726();
            if (pos == null) {
               return;
            }

            String chunkDim = Bypass.getCurrentDimension();
            if (Bypass.shouldRetainChunk(pos.field_9181, pos.field_9180, chunkDim)) {
               ci.cancel();
            }
         } catch (Throwable t) {
            BagelClient.LOGGER.error("[BypassMixin] unload gate failed", t);
         }
      }
   }
}
