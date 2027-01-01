package dev.fable.client.mixin;

import dev.fable.client.modules.render.NoParticles;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleManager.class)
public class ParticleManagerMixin {
   @Inject(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;", at = @At("HEAD"), cancellable = true, require = 0)
   private void fable$noParticles(ParticleEffect effect, double x, double y, double z, double dx, double dy, double dz, CallbackInfoReturnable<Particle> cir) {
      if (NoParticles.shouldCancelParticles()) {
         cir.setReturnValue(null);
      }
   }

   @Inject(method = "addParticle(Lnet/minecraft/client/particle/Particle;)V", at = @At("HEAD"), cancellable = true, require = 0)
   private void fable$noParticlesQueue(Particle particle, CallbackInfo ci) {
      if (NoParticles.shouldCancelParticles()) {
         ci.cancel();
      }
   }
}
