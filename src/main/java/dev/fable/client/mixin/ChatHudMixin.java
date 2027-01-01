package dev.fable.client.mixin;

import dev.fable.client.modules.render.NameProtect;
import net.minecraft.text.Text;
import net.minecraft.client.gui.hud.ChatHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatHud.class)
public class ChatHudMixin {
   @ModifyVariable(method = "addMessage(Lnet/minecraft/text/Text;)V", at = @At("HEAD"), ordinal = 0, require = 0)
   private Text fable$nameProtect(Text message) {
      return message == null ? null : NameProtect.replaceName(message);
   }
}
