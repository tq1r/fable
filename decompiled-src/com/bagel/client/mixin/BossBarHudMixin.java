package com.bagel.client.mixin;

import com.bagel.client.BagelClient;
import com.bagel.client.module.Module;
import net.minecraft.class_332;
import net.minecraft.class_337;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(class_337.class)
public class BossBarHudMixin {
   @Inject(method = "method_1796(Lnet/minecraft/class_332;)V", at = @At("HEAD"), cancellable = true, require = 0)
   private void bagel$noBossBar(class_332 context, CallbackInfo ci) {
      Module m = BagelClient.MODULES.getByName("NoBossBar");
      if (m != null && m.isEnabled()) {
         ci.cancel();
      }
   }
}
