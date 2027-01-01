package com.bagel.client.mixin;

import com.bagel.client.world.evidence.EvidenceEngine;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_2818;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(class_2818.class)
public class WorldChunkMixin {
   @Inject(at = @At("RETURN"), method = "method_12010", cancellable = false, require = 0)
   private void bagel$onBlockChanged(class_2338 pos, class_2680 state, boolean notify, CallbackInfoReturnable<class_2680> cir) {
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
