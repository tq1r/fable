package dev.fable.client.mixin;

import dev.fable.client.FableClient;
import dev.fable.client.gui.HudEditor;
import dev.fable.client.modules.render.Freecam;
import net.minecraft.client.Mouse;
import net.minecraft.client.input.MouseInput;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixin {
   @Redirect(method = "updateMouse", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;changeLookDirection(DD)V"))
   private void fable$freecamLook(ClientPlayerEntity player, double dx, double dy) {
      Freecam freecam = Freecam.get();
      if (freecam != null && freecam.isActive() && FableClient.MC.currentScreen == null) {
         freecam.rotate(dx, dy);
      } else if (!HudEditor.isEditMode() || FableClient.MC.currentScreen != null) {
         player.changeLookDirection(dx, dy);
      }
   }

   @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
   private void fable$freecamScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
      Freecam freecam = Freecam.get();
      if (freecam != null && freecam.isActive() && FableClient.MC.currentScreen == null) {
         freecam.adjustSpeed(vertical);
         ci.cancel();
      }
   }

   // 1.21.11: Mouse.onMouseButton is now (long window, MouseInput input, int action) —
   // the old (window, button, action, mods) shape no longer matches and would crash
   // with InvalidInjectionException. MouseInput carries (button, modifiers).
   @Inject(method = "onMouseButton", at = @At("HEAD"), cancellable = true, require = 0)
   private void fable$hudEditMouseButton(long window, MouseInput input, int action, CallbackInfo ci) {
      if (FableClient.MC.currentScreen == null) {
         if (HudEditor.isEditMode()) {
            double mouseX = FableClient.MC.mouse.getX() * FableClient.MC.getWindow().getScaledWidth() / FableClient.MC.getWindow().getWidth();
            double mouseY = FableClient.MC.mouse.getY() * FableClient.MC.getWindow().getScaledHeight() / FableClient.MC.getWindow().getHeight();
            if (action == 1) {
               if (HudEditor.onMouseClicked(mouseX, mouseY, input.button())) {
                  ci.cancel();
               }
            } else if (action == 0) {
               HudEditor.onMouseReleased(mouseX, mouseY, input.button());
            }
         }
      }
   }

   @Inject(method = "updateMouse", at = @At("HEAD"), cancellable = true, require = 0)
   private void fable$hudEditMouseDrag(double x, CallbackInfo ci) {
      if (FableClient.MC.currentScreen == null) {
         if (HudEditor.isEditMode()) {
            double mouseX = FableClient.MC.mouse.getX() * FableClient.MC.getWindow().getScaledWidth() / FableClient.MC.getWindow().getWidth();
            double mouseY = FableClient.MC.mouse.getY() * FableClient.MC.getWindow().getScaledHeight() / FableClient.MC.getWindow().getHeight();
            HudEditor.onMouseDragged(mouseX, mouseY, 0);
         }
      }
   }
}
