package dev.fable.client.mixin;

import dev.fable.client.FableClient;
import dev.fable.client.event.UpdateListener;
import dev.fable.client.modules.render.Freecam;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
   @Inject(at = @At("HEAD"), method = "tick()V")
   private void onTick(CallbackInfo ci) {
      UpdateListener.UpdateEvent.INSTANCE.fire(FableClient.EVENTS);
   }

   @Inject(at = @At("HEAD"), method = "doAttack()Z", cancellable = true)
   private void fable$freecamBlockAttack(CallbackInfoReturnable<Boolean> cir) {
      Freecam freecam = Freecam.get();
      if (freecam != null && freecam.isActive()) {
         cir.setReturnValue(false);
      }
   }

   @Inject(at = @At("HEAD"), method = "doItemUse()V", cancellable = true)
   private void fable$freecamBlockUse(CallbackInfo ci) {
      Freecam freecam = Freecam.get();
      if (freecam != null && freecam.isActive()) {
         ci.cancel();
      }
   }

   @Inject(at = @At("HEAD"), method = "doItemPick()V", cancellable = true)
   private void fable$freecamBlockPick(CallbackInfo ci) {
      Freecam freecam = Freecam.get();
      if (freecam != null && freecam.isActive()) {
         ci.cancel();
      }
   }
}
