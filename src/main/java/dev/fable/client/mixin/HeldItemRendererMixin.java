package dev.fable.client.mixin;

import dev.fable.client.modules.render.SwingSpeed;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class HeldItemRendererMixin {
   @Inject(method = "getHandSwingDuration", at = @At("RETURN"), cancellable = true, require = 0)
   private void fable$modifySwingDuration(CallbackInfoReturnable<Integer> cir) {
      if ((Object)this instanceof PlayerEntity) {
         int custom = SwingSpeed.getSwingDuration();
         if (custom != 6) {
            cir.setReturnValue(custom);
         }
      }
   }
}
