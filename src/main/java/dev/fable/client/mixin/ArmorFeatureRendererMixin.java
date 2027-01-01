package dev.fable.client.mixin;

import dev.fable.client.modules.render.NoArmor;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ArmorFeatureRenderer.class)
public class ArmorFeatureRendererMixin {
   @Inject(
      method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;ILnet/minecraft/client/render/entity/state/EntityRenderState;FF)V",
      at = @At("HEAD"),
      cancellable = true,
      require = 0
   )
   private void fable$noArmor(CallbackInfo ci) {
      if (NoArmor.shouldHideArmor()) {
         ci.cancel();
      }
   }
}
