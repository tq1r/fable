package com.bagel.client.mixin;

import com.bagel.client.BagelClient;
import com.bagel.client.modules.render.Fullbright;
import net.minecraft.class_1291;
import net.minecraft.class_1294;
import net.minecraft.class_6880;
import net.minecraft.class_746;
import net.minecraft.class_765;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(class_765.class)
public class LightmapTextureManagerMixin {
   @Redirect(method = "method_3313(F)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_746;method_6059(Lnet/minecraft/class_6880;)Z"))
   private boolean onHasStatusEffect(class_746 player, class_6880<class_1291> effect) {
      Fullbright fullbright = (Fullbright)BagelClient.MODULES.getByName("Fullbright");
      return fullbright != null && effect == class_1294.field_5925 && fullbright.isNightVisionForced() ? true : player.method_6059(effect);
   }
}
