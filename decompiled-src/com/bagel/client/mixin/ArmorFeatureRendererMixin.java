package com.bagel.client.mixin;

import com.bagel.client.modules.render.NoArmor;
import net.minecraft.class_1309;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_572;
import net.minecraft.class_970;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(class_970.class)
public class ArmorFeatureRendererMixin<T extends class_1309, M extends class_572<T>, A extends class_572<T>> {
   @Inject(method = "method_17157", at = @At("HEAD"), cancellable = true, require = 0)
   private void bagel$noArmor(
      class_4587 matrices,
      class_4597 vertexConsumers,
      int light,
      T entity,
      float limbAngle,
      float limbDistance,
      float partialTicks,
      float tickDelta,
      float headYaw,
      float headPitch,
      CallbackInfo ci
   ) {
      if (NoArmor.shouldHideArmor()) {
         ci.cancel();
      }
   }
}
