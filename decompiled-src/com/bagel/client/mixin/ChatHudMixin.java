package com.bagel.client.mixin;

import com.bagel.client.modules.render.NameProtect;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatHud.class)
public class ChatHudMixin {
   @ModifyVariable(method = "method_1812(Lnet/minecraft/class_2561;)V", at = @At("HEAD"), ordinal = 0, require = 0)
   private Text bagel$nameProtect(Text message) {
      return message == null ? null : NameProtect.replaceName(message);
   }
}
