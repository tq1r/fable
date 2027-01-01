package dev.fable.client.mixin;

import dev.fable.client.modules.render.Freecam;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.client.input.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends Input {
   @Inject(method = "tick", at = @At("TAIL"))
   private void fable$freezeFreecamInput(CallbackInfo ci) {
      Freecam freecam = Freecam.get();
      if (freecam != null && freecam.isActive()) {
         KeyboardInputMixin input = this;
         input.pressingForward = false;
         input.pressingBack = false;
         input.pressingLeft = false;
         input.pressingRight = false;
         input.jumping = false;
         input.sneaking = false;
         input.movementSideways = 0.0F;
         input.movementForward = 0.0F;
      }
   }
}
