package dev.fable.client.mixin;

import dev.fable.client.FableClient;
import dev.fable.client.license.LicenseManager;
import dev.fable.client.toast.Toast;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ConnectScreen.class)
public class ConnectScreenMixin {
   @Inject(at = @At("HEAD"), method = "connect", cancellable = true)
   private static void fable$blockMultiplayer(CallbackInfo ci) {
      if (FableClient.LICENSE != null) {
         LicenseManager.LicenseState state = FableClient.LICENSE.getState();
         if (state == LicenseManager.LicenseState.INVALID_KEY
            || state == LicenseManager.LicenseState.HWID_MISMATCH
            || state == LicenseManager.LicenseState.NO_KEY) {
            ci.cancel();
            if (FableClient.TOASTS != null) {
               FableClient.TOASTS.add(new Toast("License", switch (state) {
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
