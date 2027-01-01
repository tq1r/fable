package com.bagel.client.mixin;

import com.bagel.client.BagelClient;
import com.bagel.client.event.KeyEventListener;
import net.minecraft.client.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public class KeyboardMixin {
   @Inject(at = @At("HEAD"), method = "method_1466(JIIII)V", cancellable = true)
   private void onOnKey(long windowHandle, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
      KeyEventListener.KeyPressEvent event = new KeyEventListener.KeyPressEvent(key, scancode, action, modifiers);
      event.fire(BagelClient.EVENTS);
      if (event.isCancelled()) {
         ci.cancel();
      }
   }
}
