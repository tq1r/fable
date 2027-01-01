package com.bagel.client.mixin;

import com.bagel.client.BagelClient;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.modules.render.Freecam;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
   @Inject(at = @At("HEAD"), method = "method_1574()V")
   private void onTick(CallbackInfo ci) {
      UpdateListener.UpdateEvent.INSTANCE.fire(BagelClient.EVENTS);
   }

   @Inject(at = @At("HEAD"), method = "method_1536()Z", cancellable = true)
   private void bagel$freecamBlockAttack(CallbackInfoReturnable<Boolean> cir) {
      Freecam freecam = Freecam.get();
      if (freecam != null && freecam.isActive()) {
         cir.setReturnValue(false);
      }
   }

   @Inject(at = @At("HEAD"), method = "method_1583()V", cancellable = true)
   private void bagel$freecamBlockUse(CallbackInfo ci) {
      Freecam freecam = Freecam.get();
      if (freecam != null && freecam.isActive()) {
         ci.cancel();
      }
   }

   @Inject(at = @At("HEAD"), method = "method_1511()V", cancellable = true)
   private void bagel$freecamBlockPick(CallbackInfo ci) {
      Freecam freecam = Freecam.get();
      if (freecam != null && freecam.isActive()) {
         ci.cancel();
      }
   }
}
