package com.bagel.client.mixin;

import com.bagel.client.modules.render.NoArmor;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ArmorFeatureRenderer.class)
public class ArmorFeatureRendererMixin<T extends LivingEntity, M extends BipedEntityModel<T>, A extends BipedEntityModel<T>> {
   @Inject(method = "method_17157", at = @At("HEAD"), cancellable = true, require = 0)
   private void bagel$noArmor(
      MatrixStack matrices,
      VertexConsumerProvider vertexConsumers,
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
