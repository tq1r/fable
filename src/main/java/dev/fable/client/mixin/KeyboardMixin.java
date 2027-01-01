package dev.fable.client.mixin;

import dev.fable.client.FableClient;
import dev.fable.client.event.KeyEventListener;
import net.minecraft.client.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public class KeyboardMixin {
   @Inject(at = @At("HEAD"), method = "onKey(JIIII)V", cancellable = true)
   private void onOnKey(long windowHandle, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
      KeyEventListener.KeyPressEvent event = new KeyEventListener.KeyPressEvent(key, scancode, action, modifiers);
      event.fire(FableClient.EVENTS);
      if (event.isCancelled()) {
         ci.cancel();
      }
   }
}
