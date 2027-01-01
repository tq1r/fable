package dev.fable.client.mixin;

import dev.fable.client.modules.render.NoGlint;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemRenderer.class)
public class ItemRendererMixin {
   @Inject(
      method = "getItemGlintConsumer(Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/render/RenderLayer;ZZ)Lnet/minecraft/client/render/VertexConsumer;",
      at = @At("HEAD"),
      cancellable = true,
      require = 0
   )
   private static void fable$noGlint(VertexConsumerProvider provider, RenderLayer layer, boolean solid, boolean glint, CallbackInfoReturnable<VertexConsumer> cir) {
      if (NoGlint.shouldCancelGlint()) {
         cir.setReturnValue(provider.getBuffer(layer));
      }
   }

   @Inject(
      method = "getSpecialItemGlintConsumer(Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/render/RenderLayer;Lnet/minecraft/client/util/math/MatrixStack$Entry;)Lnet/minecraft/client/render/VertexConsumer;",
      at = @At("HEAD"),
      cancellable = true,
      require = 0
   )
   private static void fable$noGlintSpecial(VertexConsumerProvider provider, RenderLayer layer, MatrixStack.Entry matrixEntry, CallbackInfoReturnable<VertexConsumer> cir) {
      if (NoGlint.shouldCancelGlint()) {
         cir.setReturnValue(provider.getBuffer(layer));
      }
   }
}
