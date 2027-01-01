package com.bagel.client.mixin;

import com.bagel.client.BagelClient;
import com.bagel.client.gui.HudEditor;
import com.bagel.client.modules.render.Freecam;
import net.minecraft.client.Mouse;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixin {
   @Redirect(method = "method_1606", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_746;method_5872(DD)V"))
   private void bagel$freecamLook(ClientPlayerEntity player, double dx, double dy) {
      Freecam freecam = Freecam.get();
      if (freecam != null && freecam.isActive() && BagelClient.MC.field_1755 == null) {
         freecam.rotate(dx, dy);
      } else if (!HudEditor.isEditMode() || BagelClient.MC.field_1755 != null) {
         player.method_5872(dx, dy);
      }
   }

   @Inject(method = "method_1598", at = @At("HEAD"), cancellable = true)
   private void bagel$freecamScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
      Freecam freecam = Freecam.get();
      if (freecam != null && freecam.isActive() && BagelClient.MC.field_1755 == null) {
         freecam.adjustSpeed(vertical);
         ci.cancel();
      }
   }

   @Inject(method = "method_1601", at = @At("HEAD"), cancellable = true, require = 0)
   private void bagel$hudEditMouseButton(long window, int button, int action, int mods, CallbackInfo ci) {
      if (BagelClient.MC.field_1755 == null) {
         if (HudEditor.isEditMode()) {
            double mouseX = BagelClient.MC.field_1729.method_1603() * BagelClient.MC.method_22683().method_4486() / BagelClient.MC.method_22683().method_4480();
            double mouseY = BagelClient.MC.field_1729.method_1604() * BagelClient.MC.method_22683().method_4502() / BagelClient.MC.method_22683().method_4507();
            if (action == 1) {
               if (HudEditor.onMouseClicked(mouseX, mouseY, button)) {
                  ci.cancel();
               }
            } else if (action == 0) {
               HudEditor.onMouseReleased(mouseX, mouseY, button);
            }
         }
      }
   }

   @Inject(method = "method_1606", at = @At("HEAD"), cancellable = true, require = 0)
   private void bagel$hudEditMouseDrag(double x, CallbackInfo ci) {
      if (BagelClient.MC.field_1755 == null) {
         if (HudEditor.isEditMode()) {
            double mouseX = BagelClient.MC.field_1729.method_1603() * BagelClient.MC.method_22683().method_4486() / BagelClient.MC.method_22683().method_4480();
            double mouseY = BagelClient.MC.field_1729.method_1604() * BagelClient.MC.method_22683().method_4502() / BagelClient.MC.method_22683().method_4507();
            HudEditor.onMouseDragged(mouseX, mouseY, 0);
         }
      }
   }
}
