package com.bagel.client.mixin;

import com.bagel.client.world.evidence.EvidenceEngine;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.WorldChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldChunk.class)
public class WorldChunkMixin {
   @Inject(at = @At("RETURN"), method = "method_12010", cancellable = false, require = 0)
   private void bagel$onBlockChanged(BlockPos pos, BlockState state, boolean notify, CallbackInfoReturnable<BlockState> cir) {
      try {
         EvidenceEngine engine = EvidenceEngine.getInstance();
         if (!engine.isActive()) {
            return;
         }

         int cx = pos.method_10263() >> 4;
         int cz = pos.method_10260() >> 4;
         engine.markDirty(cx, cz);
      } catch (Throwable var8) {
      }
   }
}
