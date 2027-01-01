package com.bagel.client.mixin;

import com.bagel.client.BagelClient;
import com.bagel.client.gui.LicenseKeyScreen;
import com.bagel.client.license.LicenseManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
   protected TitleScreenMixin(Text title) {
      super(title);
   }

   @Inject(method = "method_25426", at = @At("TAIL"))
   private void bagel$addLicenseButton(CallbackInfo ci) {
      int bw = 110;
      int bh = 20;
      int x = this.field_22789 - bw - 8;
      int y = (int)(this.field_22790 * 0.75) - bh - 4;
      MutableText label;
      if (BagelClient.LICENSE == null) {
         label = Text.method_43470("License: Loading...").method_27692(Formatting.field_1080);
      } else {
         LicenseManager.LicenseState s = BagelClient.LICENSE.getState();
         switch (s) {
            case VALID:
               label = Text.method_43470("License: Active").method_27692(Formatting.field_1060);
               break;
            case NO_KEY:
               label = Text.method_43470("License: Enter Key").method_27692(Formatting.field_1054);
               break;
            case INVALID_KEY:
               label = Text.method_43470("License: Invalid").method_27692(Formatting.field_1061);
               break;
            case HWID_MISMATCH:
               label = Text.method_43470("License: HWID Locked").method_27692(Formatting.field_1061);
               break;
            case UNREACHABLE:
               label = Text.method_43470("License: Unreachable").method_27692(Formatting.field_1080);
               break;
            default:
               label = Text.method_43470("License: Checking...").method_27692(Formatting.field_1080);
         }
      }

      ButtonWidget btn = ButtonWidget.method_46430(label, b -> MinecraftClient.method_1551().method_1507(new LicenseKeyScreen()))
         .method_46434(x, y, bw, bh)
         .method_46431();
      this.method_37063(btn);
   }
}
