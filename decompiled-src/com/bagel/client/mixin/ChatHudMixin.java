package com.bagel.client.mixin;

import com.bagel.client.modules.render.NameProtect;
import net.minecraft.class_2561;
import net.minecraft.class_338;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(class_338.class)
public class ChatHudMixin {
   @ModifyVariable(method = "method_1812(Lnet/minecraft/class_2561;)V", at = @At("HEAD"), ordinal = 0, require = 0)
   private class_2561 bagel$nameProtect(class_2561 message) {
      return message == null ? null : NameProtect.replaceName(message);
   }
}
