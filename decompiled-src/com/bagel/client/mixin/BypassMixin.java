package com.bagel.client.mixin;

import com.bagel.client.BagelClient;
import com.bagel.client.modules.render.Bypass;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.UnloadChunkS2CPacket;
import net.minecraft.util.math.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public class BypassMixin {
   @Inject(at = @At("HEAD"), method = "method_11107", cancellable = true, require = 0)
   private void bagel$bypassChunkUnload(UnloadChunkS2CPacket packet, CallbackInfo ci) {
      if (packet != null) {
         try {
            ChunkPos pos = packet.comp_1726();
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
