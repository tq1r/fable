package dev.fable.client.gui;

import dev.fable.client.FableClient;
import dev.fable.client.modules.hud.StreamerBlocks;
import net.minecraft.text.Text;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

public final class HudEditorScreen extends Screen {
   public HudEditorScreen() {
      super(Text.literal("Fable HUD Editor"));
   }

   public boolean shouldPause() {
      return false;
   }

   public void render(DrawContext context, int mouseX, int mouseY, float delta) {
      super.render(context, mouseX, mouseY, delta);
   }

   public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      StreamerBlocks sb = (StreamerBlocks)FableClient.MODULES.getByName("Streamer Blocks");
      if (sb != null && sb.isEnabled() && sb.onMouseClicked(mouseX, mouseY, button)) {
         return true;
      } else {
         return HudEditor.onMouseClicked(mouseX, mouseY, button) ? true : super.mouseClicked(mouseX, mouseY, button);
      }
   }

   public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
      StreamerBlocks sb = (StreamerBlocks)FableClient.MODULES.getByName("Streamer Blocks");
      if (sb != null && sb.isEnabled() && sb.onMouseDragged(mouseX, mouseY, button)) {
         return true;
      } else {
         return HudEditor.onMouseDragged(mouseX, mouseY, button) ? true : super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
      }
   }

   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      StreamerBlocks sb = (StreamerBlocks)FableClient.MODULES.getByName("Streamer Blocks");
      if (sb != null && sb.isEnabled() && sb.onMouseReleased(mouseX, mouseY, button)) {
         return true;
      } else {
         return HudEditor.onMouseReleased(mouseX, mouseY, button) ? true : super.mouseReleased(mouseX, mouseY, button);
      }
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (keyCode != 296 && keyCode != 256) {
         return super.keyPressed(keyCode, scanCode, modifiers);
      }

      this.close();
      return true;
   }

   public void close() {
      if (HudEditor.isEditMode()) {
         HudEditor.toggleEditMode();
      }

      super.close();
   }

   public void removed() {
      if (HudEditor.isEditMode()) {
         HudEditor.toggleEditMode();
      }

      super.removed();
   }
}
