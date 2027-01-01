package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.WorldRenderListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.util.RenderUtils;

public final class ChunkBorders extends Module {
   public ChunkBorders() {
      super("Chunk Borders", "Renders beacon beams at chunk corners.", Category.WORLD);
      BagelClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
   }

   private void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null && BagelClient.MC.field_1687 != null) {
         int px = BagelClient.MC.field_1724.method_31477() >> 4;
         int pz = BagelClient.MC.field_1724.method_31479() >> 4;
         int py = BagelClient.MC.field_1724.method_31478();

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
