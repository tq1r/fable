package dev.fable.client.mixin;

import dev.fable.client.world.evidence.EvidenceEngine;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.BlockState;
import net.minecraft.world.chunk.WorldChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldChunk.class)
public class WorldChunkMixin {
   @Inject(at = @At("RETURN"), method = "setBlockState", cancellable = false, require = 0)
   private void fable$onBlockChanged(BlockPos pos, BlockState state, boolean notify, CallbackInfoReturnable<BlockState> cir) {
      try {
         EvidenceEngine engine = EvidenceEngine.getInstance();
         if (!engine.isActive()) {
            return;
         }

         int cx = pos.getX() >> 4;
         int cz = pos.getZ() >> 4;
         engine.markDirty(cx, cz);
      } catch (Throwable var8) {
      }
   }
}
