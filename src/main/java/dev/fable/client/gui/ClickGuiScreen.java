package dev.fable.client.gui;

import dev.fable.client.FableClient;
import dev.fable.client.render.nanovg.NVGRenderer;
import dev.fable.client.util.SoundManager;
import net.minecraft.text.Text;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

public final class ClickGuiScreen extends Screen {
   private final ClickGui gui;
   private final long createdTime = System.currentTimeMillis();
   private static final int GEAR_SIZE = 16;
   private static final int GEAR_MARGIN = 8;

   public ClickGuiScreen(ClickGui gui) {
      super(Text.literal("Fable Client GUI"));
      this.gui = gui;
   }

   public boolean shouldPause() {
      return false;
   }

   public void render(DrawContext context, int mouseX, int mouseY, float delta) {
      if (this.gui.checkNvgAvailable()) {
         try {
            NVGRenderer vg = NVGRenderer.get();
            float w = this.width;
            float h = this.height;
            float ratio = (float)FableClient.MC.getWindow().getScaleFactor();
            vg.beginFrame(w, h, ratio);
            this.gui.renderNvg(vg, mouseX, mouseY, w, h);
            vg.endFrame();
         } catch (Throwable t) {
            FableClient.LOGGER.warn("[NanoVG] renderNvg failed — falling back to DrawContext", t);
            this.gui.disableNvg();
         }
      }

      this.gui.render(context, mouseX, mouseY, delta);
   }

   public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      int gearX = this.width - 16 - 8;
      int gearY = 8;
      if (button == 0 && mouseX >= gearX && mouseX <= gearX + 16 && mouseY >= gearY && mouseY <= gearY + 16) {
         SoundManager.get().click();
         this.client.setScreen(new SettingsOverlay(this.gui));
         return true;
      }

      boolean handled = this.gui.onMouseClicked(mouseX, mouseY, button);
      if (handled) {
         SoundManager.get().click();
      }

      return handled ? true : super.mouseClicked(mouseX, mouseY, button);
   }

   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      this.gui.onMouseReleased(mouseX, mouseY, button);
      return super.mouseReleased(mouseX, mouseY, button);
   }

   public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
      return this.gui.onMouseDragged(mouseX, mouseY, button, deltaX, deltaY) ? true : super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      return this.gui.onMouseScrolled(mouseX, mouseY, verticalAmount) ? true : super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (this.gui.isBinding()) {
         this.gui.onKeyPressed(keyCode, scanCode, modifiers);
         return true;
      }

      if (keyCode == FableClient.getGuiKey() && System.currentTimeMillis() - this.createdTime < 250L) {
         return true;
      }

      if (keyCode == FableClient.getGuiKey()) {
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
         return super.keyPressed(keyCode, scanCode, modifiers);
      }
   }

   public boolean charTyped(char code, int modifiers) {
      return this.gui.charTyped(code, modifiers) ? true : super.charTyped(code, modifiers);
   }

   public void close() {
      this.gui.saveOnClose();
      super.close();
   }

   public void removed() {
      this.gui.saveOnClose();
      super.removed();
   }
}
