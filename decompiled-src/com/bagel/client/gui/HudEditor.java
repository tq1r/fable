package com.bagel.client.gui;

import com.bagel.client.BagelClient;
import com.bagel.client.module.Module;
import com.bagel.client.util.ColorUtil;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.gui.DrawContext;

public final class HudEditor {
   private static final List<HudEditor.Bound> bounds = new ArrayList<>();
   private static int nextIndex = 0;
   private static boolean editMode = false;
   private static int selectedIdx = -1;
   private static int editKeybind = -1;
   private static final Map<String, int[]> customPositions = new HashMap<>();

   private HudEditor() {
   }

   public static boolean isEditMode() {
      return editMode;
   }

   public static void toggleEditMode() {
      editMode = !editMode;
      selectedIdx = -1;
      if (!editMode) {
         BagelClient.CONFIG.scheduleSave();
      }
   }

   public static void setEditKeybind(int key) {
      editKeybind = key;
   }

   public static int getEditKeybind() {
      return editKeybind;
   }

   public static void startFrame() {
      bounds.clear();
      nextIndex = 0;
   }

   public static void registerBounds(Module module, int x, int y, int w, int h) {
      bounds.add(new HudEditor.Bound(nextIndex++, module, x, y, w, h));
   }

   public static void renderEditOverlay(DrawContext ctx) {
      if (editMode) {
         long now = System.currentTimeMillis();
         double pulse = 0.6 + 0.4 * Math.sin(now % 1500L / 1500.0 * Math.PI * 2.0);

         for (int i = 0; i < bounds.size(); i++) {
            HudEditor.Bound b = bounds.get(i);
            boolean selected = i == selectedIdx;
            int accent = -858940;
            int borderColor = ColorUtil.withAlpha(selected ? -1 : accent, selected ? 0.9 : pulse);
            int bgColor = ColorUtil.withAlpha(selected ? 822083583 : 543187040, pulse * 0.3);
            ctx.method_25294(b.x - 2, b.y - 2, b.x + b.w + 2, b.y + b.h + 2, bgColor);
            ctx.method_25294(b.x - 2, b.y - 2, b.x + b.w + 2, b.y - 1, borderColor);
            ctx.method_25294(b.x - 2, b.y + b.h + 1, b.x + b.w + 2, b.y + b.h + 2, borderColor);
            ctx.method_25294(b.x - 2, b.y - 2, b.x - 1, b.y + b.h + 2, borderColor);
            ctx.method_25294(b.x + b.w + 1, b.y - 2, b.x + b.w + 2, b.y + b.h + 2, borderColor);
            String label = b.module.getName();
            int labelW = BagelClient.MC.field_1772.method_1727(label);
            int labelX = b.x + b.w / 2 - labelW / 2;
            int labelY = b.y - 12;
            ctx.method_25294(labelX - 3, labelY - 1, labelX + labelW + 3, labelY + 9, ColorUtil.withAlpha(-535489256, pulse));
            ctx.method_51433(BagelClient.MC.field_1772, label, labelX, labelY, borderColor, false);
            if (selected) {
               String coords = "(" + b.x + ", " + b.y + ")";
               int coordsW = BagelClient.MC.field_1772.method_1727(coords);
               ctx.method_51433(BagelClient.MC.field_1772, coords, b.x + b.w + 4, b.y, -1, false);
            }
         }

         int sw = BagelClient.MC.method_22683().method_4486();
         int btnX = sw - 24;
         int btnY = 4;
         ctx.method_25294(btnX, btnY, btnX + 20, btnY + 20, ColorUtil.withAlpha(12938078, 0.8));
         ctx.method_25294(btnX + 1, btnY + 1, btnX + 19, btnY + 19, ColorUtil.withAlpha(0, 0.3));
         int xW = BagelClient.MC.field_1772.method_1727("✕");
         ctx.method_51433(BagelClient.MC.field_1772, "✕", btnX + (20 - xW) / 2, btnY + 6 + 1, -1, false);
         String inst;
         if (selectedIdx >= 0 && selectedIdx < bounds.size()) {
            HudEditor.Bound sel = bounds.get(selectedIdx);
            inst = "Selected: " + sel.module.getName() + "  |  Arrows: move  |  Click X to exit";
         } else {
            inst = "Click a HUD element to select  |  Arrows to move  |  Click X to exit";
         }

         int instW = BagelClient.MC.field_1772.method_1727(inst);
         int instX = sw / 2 - instW / 2;
         ctx.method_25294(instX - 6, 4, instX + instW + 6, 14, ColorUtil.withAlpha(-267053800, pulse));
         ctx.method_51433(BagelClient.MC.field_1772, inst, instX, 5, ColorUtil.withAlpha(-858940, pulse), false);
      }
   }

   public static boolean onMouseClicked(double mouseX, double mouseY, int button) {
      if (editMode && button == 0) {
         int sw = BagelClient.MC.method_22683().method_4486();
         int btnX = sw - 24;
         if (mouseX >= btnX && mouseX <= btnX + 20 && mouseY >= 4.0 && mouseY <= 24.0) {
            toggleEditMode();
            return true;
         }

         selectedIdx = -1;

         for (int i = bounds.size() - 1; i >= 0; i--) {
            HudEditor.Bound b = bounds.get(i);
            if (mouseX >= b.x - 2 && mouseX <= b.x + b.w + 2 && mouseY >= b.y - 2 && mouseY <= b.y + b.h + 2) {
               selectedIdx = i;
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean onMouseDragged(double mouseX, double mouseY, int button) {
      if (editMode && selectedIdx >= 0 && selectedIdx < bounds.size()) {
         HudEditor.Bound b = bounds.get(selectedIdx);
         int newX = (int)mouseX - b.w / 2;
         int newY = (int)mouseY - b.h / 2;
         int screenW = BagelClient.MC.method_22683().method_4486();
         int screenH = BagelClient.MC.method_22683().method_4502();
         newX = Math.max(0, Math.min(screenW - b.w, newX));
         newY = Math.max(0, Math.min(screenH - b.h, newY));
         setModulePosition(b.module, newX, newY);
         return true;
      } else {
         return false;
      }
   }

   public static boolean onMouseReleased(double mouseX, double mouseY, int button) {
      return false;
   }

   public static boolean onKeyPressed(int keyCode, int action) {
      if (editMode && action == 1) {
         if (selectedIdx >= 0 && selectedIdx < bounds.size()) {
            HudEditor.Bound b = bounds.get(selectedIdx);
            int[] pos = getCustomPosition(b.module.getName());
            int curX = pos != null ? pos[0] : b.x;
            int curY = pos != null ? pos[1] : b.y;
            int step = 1;
            if (keyCode == 262) {
               setModulePosition(b.module, curX + step, curY);
               return true;
            } else if (keyCode == 263) {
               setModulePosition(b.module, curX - step, curY);
               return true;
            } else if (keyCode == 264) {
               setModulePosition(b.module, curX, curY + step);
               return true;
            } else if (keyCode == 265) {
               setModulePosition(b.module, curX, curY - step);
               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static int[] getCustomPosition(String moduleName) {
      int[] pos = customPositions.get(moduleName);
      return pos != null && pos[0] >= 0 ? pos : null;
   }

   public static void setModulePosition(Module module, int x, int y) {
      customPositions.put(module.getName(), new int[]{x, y});
   }

   public static void resetModulePosition(String moduleName) {
      customPositions.remove(moduleName);
   }

   public static void resetAllPositions() {
      customPositions.clear();
      BagelClient.CONFIG.scheduleSave();
   }

   public static JsonObject savePositions() {
      JsonObject json = new JsonObject();

      for (Entry<String, int[]> entry : customPositions.entrySet()) {
         JsonArray arr = new JsonArray();
         arr.add(entry.getValue()[0]);
         arr.add(entry.getValue()[1]);
         json.add(entry.getKey(), arr);
      }

      return json;
   }

   public static void loadPositions(JsonObject json) {
      customPositions.clear();

      for (Entry<String, JsonElement> entry : json.entrySet()) {
         try {
            JsonArray arr = entry.getValue().getAsJsonArray();
            customPositions.put(entry.getKey(), new int[]{arr.get(0).getAsInt(), arr.get(1).getAsInt()});
         } catch (Exception var4) {
         }
      }
   }

   private static final class Bound {
      final int index;
      final Module module;
      final int x;
      final int y;
      final int w;
      final int h;

      Bound(int index, Module module, int x, int y, int w, int h) {
         this.index = index;
         this.module = module;
         this.x = x;
         this.y = y;
         this.w = w;
         this.h = h;
      }
   }
}
