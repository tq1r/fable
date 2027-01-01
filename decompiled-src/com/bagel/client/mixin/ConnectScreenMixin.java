package com.bagel.client.mixin;

import com.bagel.client.BagelClient;
import com.bagel.client.license.LicenseManager;
import com.bagel.client.toast.Toast;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ConnectScreen.class)
public class ConnectScreenMixin {
   @Inject(at = @At("HEAD"), method = "method_36877", cancellable = true)
   private static void bagel$blockMultiplayer(CallbackInfo ci) {
      if (BagelClient.LICENSE != null) {
         LicenseManager.LicenseState state = BagelClient.LICENSE.getState();
         if (state == LicenseManager.LicenseState.INVALID_KEY
            || state == LicenseManager.LicenseState.HWID_MISMATCH
            || state == LicenseManager.LicenseState.NO_KEY) {
            ci.cancel();
            if (BagelClient.TOASTS != null) {
               BagelClient.TOASTS.add(new Toast("License", switch (state) {
                  case NO_KEY -> "No key — click License on title screen";
                  case INVALID_KEY -> "Key invalid or revoked";
                  case HWID_MISMATCH -> "Key bound to other machine";
                  default -> "License required";
               }, Toast.Tone.LICENSE));
            }
         }
      }
   }
}
