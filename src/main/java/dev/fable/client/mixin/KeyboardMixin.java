package dev.fable.client.mixin;

import dev.fable.client.FableClient;
import dev.fable.client.event.KeyEventListener;
import net.minecraft.client.Keyboard;
import net.minecraft.client.input.KeyInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public class KeyboardMixin {
   @Inject(at = @At("HEAD"), method = "onKey(JILnet/minecraft/client/input/KeyInput;)V", cancellable = true)
   private void onOnKey(long windowHandle, int action, KeyInput keyInput, CallbackInfo ci) {
      KeyEventListener.KeyPressEvent event = new KeyEventListener.KeyPressEvent(keyInput.key(), keyInput.scancode(), action, keyInput.modifiers());
      event.fire(FableClient.EVENTS);
      if (event.isCancelled()) {
         ci.cancel();
      }
   }
}
