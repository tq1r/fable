package dev.fable.client.mixin;

import dev.fable.client.FableClient;
import dev.fable.client.modules.render.GeodeChecker;
import dev.fable.client.modules.render.SuspiciousChunks;
import java.util.List;
import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.LightData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public class LightDataMixin {
   @Inject(at = @At("HEAD"), method = "onChunkData", cancellable = false, require = 0)
   private void fable$captureLightData(ChunkDataS2CPacket packet, CallbackInfo ci) {
      try {
         LightData lightData = packet.getLightData();
         if (lightData == null) {
            return;
         }

         int cx = packet.getChunkX();
         int cz = packet.getChunkZ();
         List<byte[]> blockNibbles = lightData.getBlockNibbles();
         SuspiciousChunks sus = (SuspiciousChunks)FableClient.MODULES.getByName("Suspicious Chunks");
         if (sus != null) {
            sus.onLightDataReceived(cx, cz, blockNibbles);
         }

         GeodeChecker gc = GeodeChecker.get();
         if (gc != null) {
            gc.onLightDataReceived(
               cx,
               cz,
               lightData.getInitedBlock(),
               lightData.getUninitedBlock(),
               blockNibbles,
               lightData.getInitedSky(),
               lightData.getUninitedSky(),
               lightData.getSkyNibbles()
            );
         }
      } catch (Throwable var9) {
      }
   }
}
