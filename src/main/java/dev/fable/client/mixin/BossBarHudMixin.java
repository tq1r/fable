package dev.fable.client.mixin;

import dev.fable.client.FableClient;
import dev.fable.client.module.Module;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.BossBarHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BossBarHud.class)
public class BossBarHudMixin {
   @Inject(method = "render(Lnet/minecraft/client/gui/DrawContext;)V", at = @At("HEAD"), cancellable = true, require = 0)
   private void fable$noBossBar(DrawContext context, CallbackInfo ci) {
      Module m = FableClient.MODULES.getByName("NoBossBar");
      if (m != null && m.isEnabled()) {
         ci.cancel();
      }
   }
}
