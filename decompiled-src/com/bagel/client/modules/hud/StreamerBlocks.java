package com.bagel.client.modules.hud;

import com.bagel.client.BagelClient;
import com.bagel.client.event.GuiRenderListener;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.ColorSetting;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.util.ColorUtil;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;

public final class StreamerBlocks extends HudModule {
   private static final int DEFAULT_COLOR = -15461354;
   private static final int BORDER_COLOR = -14013904;
   private static final int HANDLE_COLOR = -5723984;
   private static final int HANDLE_SIZE = 6;
   private static final int MIN_BLOCK_SIZE = 10;
   private final ColorSetting blockColor = new ColorSetting("Color", "Block fill color.", -15461354);
   private final SliderSetting opacity = new SliderSetting("Opacity", "How opaque the blocks are.", 1.0, 0.3, 1.0, 0.05, "");
   private final CheckboxSetting showBorders = new CheckboxSetting("Borders", "Show borders on blocks (for editing).", true);
   private final List<StreamerBlocks.Block> blocks = new ArrayList<>();
   private StreamerBlocks.InteractionState interaction = StreamerBlocks.InteractionState.NONE;
   private StreamerBlocks.Block activeBlock = null;
   private int dragStartX;
   private int dragStartY;
   private int dragOrigX;
   private int dragOrigY;
   private int dragOrigW;
   private int dragOrigH;

   public StreamerBlocks() {
      super("Streamer Blocks", "Draggable cover blocks to hide screen info while streaming.");
      this.addSetting(this.blockColor);
      this.addSetting(this.opacity);
      this.addSetting(this.showBorders);
      this.setDefaultKeybind(0);
      BagelClient.EVENTS.add(GuiRenderListener.class, this::onGuiRender);
      BagelClient.EVENTS.add(UpdateListener.class, this::onUpdate);
   }

   private void onUpdate(UpdateListener.UpdateEvent event) {
   }

   private void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null) {
         DrawContext ctx = event.context;
         boolean editing = BagelClient.MC.field_1755 != null;
         double alpha = this.opacity.getValue();
         int fillColor = ColorUtil.withAlpha(this.blockColor.getColor(), alpha);

         for (StreamerBlocks.Block block : this.blocks) {
            ctx.method_25294(block.x, block.y, block.x + block.w, block.y + block.h, fillColor);
            if (this.showBorders.isChecked() && editing) {
               int border = ColorUtil.withAlpha(-14013904, alpha);
               ctx.method_25294(block.x, block.y, block.x + block.w, block.y + 1, border);
               ctx.method_25294(block.x, block.y + block.h - 1, block.x + block.w, block.y + block.h, border);
               ctx.method_25294(block.x, block.y, block.x + 1, block.y + block.h, border);
               ctx.method_25294(block.x + block.w - 1, block.y, block.x + block.w, block.y + block.h, border);
               ctx.method_25294(block.x + block.w - 6, block.y + block.h - 6, block.x + block.w, block.y + block.h, ColorUtil.withAlpha(-5723984, alpha));
            }
         }
      }
   }

   public boolean onMouseClicked(double mouseX, double mouseY, int button) {
      if (!this.isEnabled()) {
         return false;
      }

      if (button != 0 && button != 1) {
         return false;
      }

      for (int i = this.blocks.size() - 1; i >= 0; i--) {
         StreamerBlocks.Block block = this.blocks.get(i);
         if (mouseX >= block.x + block.w - 6 && mouseX <= block.x + block.w && mouseY >= block.y + block.h - 6 && mouseY <= block.y + block.h && button == 0) {
            this.interaction = StreamerBlocks.InteractionState.RESIZING;
            this.activeBlock = block;
            this.dragStartX = (int)mouseX;
            this.dragStartY = (int)mouseY;
            this.dragOrigW = block.w;
            this.dragOrigH = block.h;
            return true;
         }

         if (mouseX >= block.x && mouseX <= block.x + block.w && mouseY >= block.y && mouseY <= block.y + block.h) {
            if (button == 0) {
               this.interaction = StreamerBlocks.InteractionState.MOVING;
               this.activeBlock = block;
               this.dragStartX = (int)mouseX;
               this.dragStartY = (int)mouseY;
               this.dragOrigX = block.x;
               this.dragOrigY = block.y;
               return true;
            }

            if (button == 1) {
               this.blocks.remove(i);
               BagelClient.CONFIG.scheduleSave();
               return true;
            }
         }
      }

      if (button == 0) {
         this.interaction = StreamerBlocks.InteractionState.CREATING;
         this.activeBlock = new StreamerBlocks.Block((int)mouseX, (int)mouseY, 1, 1);
         this.blocks.add(this.activeBlock);
         this.dragStartX = (int)mouseX;
         this.dragStartY = (int)mouseY;
         return true;
      } else {
         return false;
      }
   }

   public boolean onMouseDragged(double mouseX, double mouseY, int button) {
      if (!this.isEnabled() || this.activeBlock == null) {
         return false;
      }

      if (button != 0) {
         return false;
      }

      int dx = (int)mouseX - this.dragStartX;
      int dy = (int)mouseY - this.dragStartY;
      switch (this.interaction) {
         case CREATING:
            int startX = Math.min(this.dragStartX, (int)mouseX);
            int startY = Math.min(this.dragStartY, (int)mouseY);
            int endX = Math.max(this.dragStartX, (int)mouseX);
            int endY = Math.max(this.dragStartY, (int)mouseY);
            this.activeBlock.x = startX;
            this.activeBlock.y = startY;
            this.activeBlock.w = Math.max(10, endX - startX);
            this.activeBlock.h = Math.max(10, endY - startY);
            break;
         case MOVING:
            this.activeBlock.x = this.dragOrigX + dx;
            this.activeBlock.y = this.dragOrigY + dy;
            int sw = BagelClient.MC.method_22683().method_4486();
            int sh = BagelClient.MC.method_22683().method_4502();
            this.activeBlock.x = Math.max(0, Math.min(sw - this.activeBlock.w, this.activeBlock.x));
            this.activeBlock.y = Math.max(0, Math.min(sh - this.activeBlock.h, this.activeBlock.y));
            break;
         case RESIZING:
            this.activeBlock.w = Math.max(10, this.dragOrigW + dx);
            this.activeBlock.h = Math.max(10, this.dragOrigH + dy);
      }

      return true;
   }

   public boolean onMouseReleased(double mouseX, double mouseY, int button) {
      if (this.interaction == StreamerBlocks.InteractionState.NONE) {
         return false;
      }

      if (this.interaction != StreamerBlocks.InteractionState.CREATING || this.activeBlock == null || this.activeBlock.w > 10 && this.activeBlock.h > 10) {
         BagelClient.CONFIG.scheduleSave();
      } else {
         this.blocks.remove(this.activeBlock);
      }

      this.interaction = StreamerBlocks.InteractionState.NONE;
      this.activeBlock = null;
      return true;
   }

   public void save(JsonObject json) {
      JsonArray arr = new JsonArray();

      for (StreamerBlocks.Block block : this.blocks) {
         JsonObject b = new JsonObject();
         b.addProperty("x", block.x);
         b.addProperty("y", block.y);
         b.addProperty("w", block.w);
         b.addProperty("h", block.h);
         arr.add(b);
      }

      json.add("blocks", arr);
   }

   public void load(JsonObject json) {
      this.blocks.clear();
      if (json.has("blocks")) {
         for (JsonElement el : json.getAsJsonArray("blocks")) {
            JsonObject b = el.getAsJsonObject();
            this.blocks.add(new StreamerBlocks.Block(b.get("x").getAsInt(), b.get("y").getAsInt(), b.get("w").getAsInt(), b.get("h").getAsInt()));
         }
      }
   }

   private static final class Block {
      int x;
      int y;
      int w;
      int h;

      Block(int x, int y, int w, int h) {
         this.x = x;
         this.y = y;
         this.w = w;
         this.h = h;
      }
   }

   private enum InteractionState {
      NONE,
      CREATING,
      MOVING,
      RESIZING;
   }
}
