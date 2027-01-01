package com.bagel.client.gui;

import com.bagel.client.BagelClient;
import com.bagel.client.modules.hud.StreamerBlocks;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class HudEditorScreen extends Screen {
   public HudEditorScreen() {
      super(Text.method_43470("Bagel HUD Editor"));
   }

   public boolean method_25421() {
      return false;
   }

   public void method_25394(DrawContext context, int mouseX, int mouseY, float delta) {
      super.method_25394(context, mouseX, mouseY, delta);
   }

   public void method_25420(DrawContext context, int mouseX, int mouseY, float delta) {
   }

   public boolean method_25402(double mouseX, double mouseY, int button) {
      StreamerBlocks sb = (StreamerBlocks)BagelClient.MODULES.getByName("Streamer Blocks");
      if (sb != null && sb.isEnabled() && sb.onMouseClicked(mouseX, mouseY, button)) {
         return true;
      } else {
         return HudEditor.onMouseClicked(mouseX, mouseY, button) ? true : super.method_25402(mouseX, mouseY, button);
      }
   }

   public boolean method_25403(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
      StreamerBlocks sb = (StreamerBlocks)BagelClient.MODULES.getByName("Streamer Blocks");
      if (sb != null && sb.isEnabled() && sb.onMouseDragged(mouseX, mouseY, button)) {
         return true;
      } else {
         return HudEditor.onMouseDragged(mouseX, mouseY, button) ? true : super.method_25403(mouseX, mouseY, button, deltaX, deltaY);
      }
   }

   public boolean method_25406(double mouseX, double mouseY, int button) {
      StreamerBlocks sb = (StreamerBlocks)BagelClient.MODULES.getByName("Streamer Blocks");
      if (sb != null && sb.isEnabled() && sb.onMouseReleased(mouseX, mouseY, button)) {
         return true;
      } else {
         return HudEditor.onMouseReleased(mouseX, mouseY, button) ? true : super.method_25406(mouseX, mouseY, button);
      }
   }

   public boolean method_25404(int keyCode, int scanCode, int modifiers) {
      if (keyCode != 296 && keyCode != 256) {
         return super.method_25404(keyCode, scanCode, modifiers);
      }

      this.method_25419();
      return true;
   }

   public void method_25419() {
      if (HudEditor.isEditMode()) {
         HudEditor.toggleEditMode();
      }

      super.method_25419();
   }

   public void method_25432() {
      if (HudEditor.isEditMode()) {
         HudEditor.toggleEditMode();
      }

      super.method_25432();
   }
}
