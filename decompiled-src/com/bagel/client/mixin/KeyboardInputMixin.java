package com.bagel.client.mixin;

import com.bagel.client.modules.render.Freecam;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends Input {
   @Inject(method = "method_3129", at = @At("TAIL"))
   private void bagel$freezeFreecamInput(CallbackInfo ci) {
      Freecam freecam = Freecam.get();
      if (freecam != null && freecam.isActive()) {
         KeyboardInputMixin input = this;
         input.field_3910 = false;
         input.field_3909 = false;
         input.field_3908 = false;
         input.field_3906 = false;
         input.field_3904 = false;
         input.field_3903 = false;
         input.field_3907 = 0.0F;
         input.field_3905 = 0.0F;
      }
   }
}
