package dev.fable.client.mixin;

import dev.fable.client.modules.render.Freecam;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.Vec2f;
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
         input.playerInput = new PlayerInput(false, false, false, false, false, false, false);
         input.movementVector = new Vec2f(0.0F, 0.0F);
      }
   }
}
