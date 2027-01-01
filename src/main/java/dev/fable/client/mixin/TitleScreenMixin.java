package dev.fable.client.mixin;

import dev.fable.client.FableClient;
import dev.fable.client.gui.LicenseKeyScreen;
import dev.fable.client.license.LicenseManager;
import net.minecraft.util.Formatting;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.text.MutableText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
   protected TitleScreenMixin(Text title) {
      super(title);
   }

   @Inject(method = "init", at = @At("TAIL"))
   private void fable$addLicenseButton(CallbackInfo ci) {
      int bw = 110;
      int bh = 20;
      int x = this.width - bw - 8;
      int y = (int)(this.height * 0.75) - bh - 4;
      MutableText label;
      if (FableClient.LICENSE == null) {
         label = Text.literal("License: Loading...").formatted(Formatting.GRAY);
      } else {
         LicenseManager.LicenseState s = FableClient.LICENSE.getState();
         switch (s) {
            case VALID:
               label = Text.literal("License: Active").formatted(Formatting.GREEN);
               break;
            case NO_KEY:
               label = Text.literal("License: Enter Key").formatted(Formatting.YELLOW);
               break;
            case INVALID_KEY:
               label = Text.literal("License: Invalid").formatted(Formatting.RED);
               break;
            case HWID_MISMATCH:
               label = Text.literal("License: HWID Locked").formatted(Formatting.RED);
               break;
            case UNREACHABLE:
               label = Text.literal("License: Unreachable").formatted(Formatting.GRAY);
               break;
            default:
               label = Text.literal("License: Checking...").formatted(Formatting.GRAY);
         }
      }

      ButtonWidget btn = ButtonWidget.builder(label, b -> MinecraftClient.getInstance().setScreen(new LicenseKeyScreen()))
         .dimensions(x, y, bw, bh)
         .build();
      this.addDrawableChild(btn);
   }
}
