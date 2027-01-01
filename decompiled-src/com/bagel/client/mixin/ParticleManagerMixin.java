package com.bagel.client.mixin;

import com.bagel.client.modules.render.NoParticles;
import net.minecraft.class_2394;
import net.minecraft.class_702;
import net.minecraft.class_703;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(class_702.class)
public class ParticleManagerMixin {
   @Inject(method = "method_3056(Lnet/minecraft/class_2394;DDDDDD)Lnet/minecraft/class_703;", at = @At("HEAD"), cancellable = true, require = 0)
   private void bagel$noParticles(class_2394 effect, double x, double y, double z, double dx, double dy, double dz, CallbackInfoReturnable<class_703> cir) {
      if (NoParticles.shouldCancelParticles()) {
         cir.setReturnValue(null);
      }
   }

   @Inject(method = "method_3058(Lnet/minecraft/class_703;)V", at = @At("HEAD"), cancellable = true, require = 0)
   private void bagel$noParticlesQueue(class_703 particle, CallbackInfo ci) {
      if (NoParticles.shouldCancelParticles()) {
         ci.cancel();
      }
   }
}
