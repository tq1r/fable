package com.bagel.client.mixin;

import com.bagel.client.BagelClient;
import com.bagel.client.gui.LicenseKeyScreen;
import com.bagel.client.license.LicenseManager;
import net.minecraft.class_124;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_4185;
import net.minecraft.class_437;
import net.minecraft.class_442;
import net.minecraft.class_5250;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(class_442.class)
public abstract class TitleScreenMixin extends class_437 {
   protected TitleScreenMixin(class_2561 title) {
      super(title);
   }

   @Inject(method = "method_25426", at = @At("TAIL"))
   private void bagel$addLicenseButton(CallbackInfo ci) {
      int bw = 110;
      int bh = 20;
      int x = this.field_22789 - bw - 8;
      int y = (int)(this.field_22790 * 0.75) - bh - 4;
      class_5250 label;
      if (BagelClient.LICENSE == null) {
         label = class_2561.method_43470("License: Loading...").method_27692(class_124.field_1080);
      } else {
         LicenseManager.LicenseState s = BagelClient.LICENSE.getState();
         switch (s) {
            case VALID:
               label = class_2561.method_43470("License: Active").method_27692(class_124.field_1060);
               break;
            case NO_KEY:
               label = class_2561.method_43470("License: Enter Key").method_27692(class_124.field_1054);
               break;
            case INVALID_KEY:
               label = class_2561.method_43470("License: Invalid").method_27692(class_124.field_1061);
               break;
            case HWID_MISMATCH:
               label = class_2561.method_43470("License: HWID Locked").method_27692(class_124.field_1061);
               break;
            case UNREACHABLE:
               label = class_2561.method_43470("License: Unreachable").method_27692(class_124.field_1080);
               break;
            default:
               label = class_2561.method_43470("License: Checking...").method_27692(class_124.field_1080);
         }
      }

      class_4185 btn = class_4185.method_46430(label, b -> class_310.method_1551().method_1507(new LicenseKeyScreen()))
         .method_46434(x, y, bw, bh)
         .method_46431();
      this.method_37063(btn);
   }
}
