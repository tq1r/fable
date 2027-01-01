package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.event.WorldRenderListener;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.util.RenderUtils;

public final class ChunkBorders extends Module {
   public ChunkBorders() {
      super("Chunk Borders", "Renders beacon beams at chunk corners.", Category.WORLD);
      FableClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
   }

   private void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && FableClient.MC.player != null && FableClient.MC.world != null) {
         int px = FableClient.MC.player.getBlockX() >> 4;
         int pz = FableClient.MC.player.getBlockZ() >> 4;
         int py = FableClient.MC.player.getBlockY();

         for (int cx = px - 1; cx <= px + 1; cx++) {
            for (int cz = pz - 1; cz <= pz + 1; cz++) {
               int x = cx << 4;
               int z = cz << 4;
               RenderUtils.drawChunkBoundary(event.matrices, x, py, z, -16728876);
            }
         }
      }
   }
}
