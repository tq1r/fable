package com.bagel.client.gui;

import com.bagel.client.BagelClient;
import com.bagel.client.render.nanovg.NVGRenderer;
import com.bagel.client.util.SoundManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class ClickGuiScreen extends Screen {
   private final ClickGui gui;
   private final long createdTime = System.currentTimeMillis();
   private static final int GEAR_SIZE = 16;
   private static final int GEAR_MARGIN = 8;

   public ClickGuiScreen(ClickGui gui) {
      super(Text.method_43470("Bagel Client GUI"));
      this.gui = gui;
   }

   public boolean method_25421() {
      return false;
   }

   public void method_25394(DrawContext context, int mouseX, int mouseY, float delta) {
      if (this.gui.checkNvgAvailable()) {
         try {
            NVGRenderer vg = NVGRenderer.get();
            float w = this.field_22789;
            float h = this.field_22790;
            float ratio = (float)BagelClient.MC.method_22683().method_4495();
            vg.beginFrame(w, h, ratio);
            this.gui.renderNvg(vg, mouseX, mouseY, w, h);
            vg.endFrame();
         } catch (Throwable t) {
            BagelClient.LOGGER.warn("[NanoVG] renderNvg failed — falling back to DrawContext", t);
            this.gui.disableNvg();
         }
      }

      this.gui.render(context, mouseX, mouseY, delta);
   }

   public void method_25420(DrawContext context, int mouseX, int mouseY, float delta) {
   }

   public boolean method_25402(double mouseX, double mouseY, int button) {
      int gearX = this.field_22789 - 16 - 8;
      int gearY = 8;
      if (button == 0 && mouseX >= gearX && mouseX <= gearX + 16 && mouseY >= gearY && mouseY <= gearY + 16) {
         SoundManager.get().click();
         this.field_22787.method_1507(new SettingsOverlay(this.gui));
         return true;
      }

      boolean handled = this.gui.onMouseClicked(mouseX, mouseY, button);
      if (handled) {
         SoundManager.get().click();
      }

      return handled ? true : super.method_25402(mouseX, mouseY, button);
   }

   public boolean method_25406(double mouseX, double mouseY, int button) {
      this.gui.onMouseReleased(mouseX, mouseY, button);
      return super.method_25406(mouseX, mouseY, button);
   }

   public boolean method_25403(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
      return this.gui.onMouseDragged(mouseX, mouseY, button, deltaX, deltaY) ? true : super.method_25403(mouseX, mouseY, button, deltaX, deltaY);
   }

   public boolean method_25401(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      return this.gui.onMouseScrolled(mouseX, mouseY, verticalAmount) ? true : super.method_25401(mouseX, mouseY, horizontalAmount, verticalAmount);
   }

   public boolean method_25404(int keyCode, int scanCode, int modifiers) {
      if (this.gui.isBinding()) {
         this.gui.onKeyPressed(keyCode, scanCode, modifiers);
         return true;
      }

      if (keyCode == BagelClient.getGuiKey() && System.currentTimeMillis() - this.createdTime < 250L) {
         return true;
      }

      if (keyCode == BagelClient.getGuiKey()) {
         this.gui.requestClose();
         return true;
      }

      if (keyCode == 256) {
         if (this.gui.isSettingsOpen()) {
            this.gui.closeSettings();
            return true;
         } else if (!ClickGui.searchQuery.isEmpty()) {
            ClickGui.searchQuery = "";
            return true;
         } else {
            this.gui.requestClose();
            return true;
         }
      } else if (keyCode == 259) {
         return this.gui.onSearchKeyPressed(keyCode);
      } else if (keyCode == 257 && !ClickGui.searchQuery.isEmpty()) {
         ClickGui.searchQuery = "";
         return true;
      } else {
         return super.method_25404(keyCode, scanCode, modifiers);
      }
   }

   public boolean method_25400(char code, int modifiers) {
      return this.gui.charTyped(code, modifiers) ? true : super.method_25400(code, modifiers);
   }

   public void method_25419() {
      this.gui.saveOnClose();
      super.method_25419();
   }

   public void method_25432() {
      this.gui.saveOnClose();
      super.method_25432();
   }
}
