package dev.fable.client.gui;

import dev.fable.client.FableClient;
import dev.fable.client.modules.hud.StreamerBlocks;
import net.minecraft.text.Text;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;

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

   public boolean mouseClicked(Click click, boolean doubled) {
      double mouseX = click.x();
      double mouseY = click.y();
      int button = click.button();
      StreamerBlocks sb = (StreamerBlocks)FableClient.MODULES.getByName("Streamer Blocks");
      if (sb != null && sb.isEnabled() && sb.onMouseClicked(mouseX, mouseY, button)) {
         return true;
      } else {
         return HudEditor.onMouseClicked(mouseX, mouseY, button) ? true : super.mouseClicked(click, doubled);
      }
   }

   public boolean mouseDragged(Click click, double deltaX, double deltaY) {
      double mouseX = click.x();
      double mouseY = click.y();
      int button = click.button();
      StreamerBlocks sb = (StreamerBlocks)FableClient.MODULES.getByName("Streamer Blocks");
      if (sb != null && sb.isEnabled() && sb.onMouseDragged(mouseX, mouseY, button)) {
         return true;
      } else {
         return HudEditor.onMouseDragged(mouseX, mouseY, button) ? true : super.mouseDragged(click, deltaX, deltaY);
      }
   }

   public boolean mouseReleased(Click click) {
      double mouseX = click.x();
      double mouseY = click.y();
      int button = click.button();
      StreamerBlocks sb = (StreamerBlocks)FableClient.MODULES.getByName("Streamer Blocks");
      if (sb != null && sb.isEnabled() && sb.onMouseReleased(mouseX, mouseY, button)) {
         return true;
      } else {
         return HudEditor.onMouseReleased(mouseX, mouseY, button) ? true : super.mouseReleased(click);
      }
   }

   public boolean keyPressed(KeyInput input) {
      if (input.key() != 296 && input.key() != 256) {
         return super.keyPressed(input);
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
