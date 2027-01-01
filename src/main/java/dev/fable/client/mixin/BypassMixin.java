package dev.fable.client.mixin;

import dev.fable.client.FableClient;
import dev.fable.client.modules.render.Bypass;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.network.packet.s2c.play.UnloadChunkS2CPacket;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public class BypassMixin {
   @Inject(at = @At("HEAD"), method = "onUnloadChunk", cancellable = true, require = 0)
   private void fable$bypassChunkUnload(UnloadChunkS2CPacket packet, CallbackInfo ci) {
      if (packet != null) {
         try {
            ChunkPos pos = packet.pos();
            if (pos == null) {
               return;
            }

            String chunkDim = Bypass.getCurrentDimension();
            if (Bypass.shouldRetainChunk(pos.x, pos.z, chunkDim)) {
               ci.cancel();
            }
         } catch (Throwable t) {
            FableClient.LOGGER.error("[BypassMixin] unload gate failed", t);
         }
      }
   }
}
