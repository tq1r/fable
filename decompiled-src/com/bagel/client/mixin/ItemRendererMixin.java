package com.bagel.client.mixin;

import com.bagel.client.modules.render.NoGlint;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.ItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemRenderer.class)
public class ItemRendererMixin {
   @Inject(
      method = "method_23181(Lnet/minecraft/class_4597;Lnet/minecraft/class_1921;ZZ)Lnet/minecraft/class_4588;",
      at = @At("HEAD"),
      cancellable = true,
      require = 0
   )
   private static void bagel$noGlint(
      VertexConsumerProvider provider, RenderLayer layer, boolean solid, boolean glint, CallbackInfoReturnable<VertexConsumer> cir
   ) {
      if (NoGlint.shouldCancelGlint()) {
         cir.setReturnValue(provider.getBuffer(layer));
      }
   }
}
