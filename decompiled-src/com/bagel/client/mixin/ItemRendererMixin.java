package com.bagel.client.mixin;

import com.bagel.client.modules.render.NoGlint;
import net.minecraft.class_1921;
import net.minecraft.class_4588;
import net.minecraft.class_4597;
import net.minecraft.class_918;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(class_918.class)
public class ItemRendererMixin {
   @Inject(
      method = "method_23181(Lnet/minecraft/class_4597;Lnet/minecraft/class_1921;ZZ)Lnet/minecraft/class_4588;",
      at = @At("HEAD"),
      cancellable = true,
      require = 0
   )
   private static void bagel$noGlint(class_4597 provider, class_1921 layer, boolean solid, boolean glint, CallbackInfoReturnable<class_4588> cir) {
      if (NoGlint.shouldCancelGlint()) {
         cir.setReturnValue(provider.getBuffer(layer));
      }
   }
}
