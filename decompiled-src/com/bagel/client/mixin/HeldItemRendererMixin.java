package com.bagel.client.mixin;

import com.bagel.client.modules.render.SwingSpeed;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(class_1309.class)
public class HeldItemRendererMixin {
   @Inject(method = "method_6028", at = @At("RETURN"), cancellable = true, require = 0)
   private void bagel$modifySwingDuration(CallbackInfoReturnable<Integer> cir) {
      if (this instanceof class_1657) {
         int custom = SwingSpeed.getSwingDuration();
         if (custom != 6) {
            cir.setReturnValue(custom);
         }
      }
   }
}
