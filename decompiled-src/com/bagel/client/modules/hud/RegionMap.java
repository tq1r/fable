package com.bagel.client.modules.hud;

import com.bagel.client.BagelClient;
import com.bagel.client.event.GuiRenderListener;
import com.bagel.client.gui.ClickGui;
import com.bagel.client.gui.HudEditor;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;

public final class RegionMap extends HudModule {
   private final SliderSetting opacity = new SliderSetting("Opacity", "Background opacity of the region map.", 0.85, 0.0, 1.0, 0.05, "x");
   private final CheckboxSetting gridLines = new CheckboxSetting("Grid Lines", "Draw lines between cells.", true);
   private final CheckboxSetting cellNumbers = new CheckboxSetting("Cell Numbers", "Show region index in each cell.", false);
   private final CheckboxSetting legend = new CheckboxSetting("Legend", "Show the region type color legend.", true);
   private static final int PANEL_SIZE = 110;
   private static final int LEGEND_HEIGHT = 14;

   public RegionMap() {
      super("Region Map", "Renders the current server's region map (e.g. DonutSMP regions).");
      this.addSetting(this.opacity);
      this.addSetting(this.gridLines);
      this.addSetting(this.cellNumbers);
      this.addSetting(this.legend);
      BagelClient.EVENTS.add(GuiRenderListener.class, this::onGuiRender);
   }

   private void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null) {
         if (!BagelClient.isDebugHudOpen()) {
            RegionLayouts.RegionLayout layout = RegionLayouts.current();
            if (layout != null) {
               DrawContext ctx = event.context;
               int[] customPos = HudEditor.getCustomPosition(this.getName());
               int x;
               int y;
               if (customPos != null) {
                  x = customPos[0];
                  y = customPos[1];
               } else {
                  x = BagelClient.MC.method_22683().method_4486() - 4 - 110;
                  y = HudLayout.claim(HudLayout.Anchor.TOP_RIGHT, 124);
               }

               int playerCellX = layout.cellIndexX(BagelClient.MC.field_1724.method_23317());
               int playerCellZ = layout.cellIndexZ(BagelClient.MC.field_1724.method_23321());
               int cellSize = 110 / layout.mapSize;
               int gridPixelSize = cellSize * layout.mapSize;
               int bgAlpha = (int)(this.opacity.getValue() * 255.0);
               ctx.method_25294(x - 4, y - 4, x + gridPixelSize + 4, y + gridPixelSize + 4, ColorUtil.withAlpha(-16777216, bgAlpha / 255.0));
               ctx.method_25294(x - 4, y - 4, x + gridPixelSize + 4, y - 3, ColorUtil.withAlpha(ClickGui.CREAM, 0.6));
               ctx.method_25294(x - 4, y + gridPixelSize + 3, x + gridPixelSize + 4, y + gridPixelSize + 4, ColorUtil.withAlpha(ClickGui.CREAM, 0.6));
               ctx.method_25294(x - 4, y - 4, x - 3, y + gridPixelSize + 4, ColorUtil.withAlpha(ClickGui.CREAM, 0.6));
               ctx.method_25294(x + gridPixelSize + 3, y - 4, x + gridPixelSize + 4, y + gridPixelSize + 4, ColorUtil.withAlpha(ClickGui.CREAM, 0.6));

               for (int row = 0; row < layout.mapSize; row++) {
                  for (int col = 0; col < layout.mapSize; col++) {
                     int type = row < layout.layout.length && col < layout.layout[row].length ? layout.layout[row][col] : -1;
                     int cellX = x + col * cellSize;
                     int cellY = y + row * cellSize;
                     int color = type >= 0 && type < layout.typeColors.length ? layout.typeColors[type] : -14671840;
                     int a = (int)(bgAlpha * 0.7);
                     if (row == playerCellZ && col == playerCellX) {
                        a = Math.min(255, a + 80);
                     }

                     ctx.method_25294(cellX, cellY, cellX + cellSize, cellY + cellSize, a << 24 | color & 16777215);
                     if (this.cellNumbers.isChecked() && type >= 0 && type < layout.typeNames.length) {
                        ctx.method_51433(BagelClient.MC.field_1772, Integer.toString(type), cellX + 1, cellY + 1, ColorUtil.withAlpha(-1, 0.7), false);
                     }

                     if (this.gridLines.isChecked()) {
                        ctx.method_25294(cellX, cellY, cellX + cellSize, cellY + 1, ColorUtil.withAlpha(-16777216, 0.4));
                        ctx.method_25294(cellX, cellY, cellX + 1, cellY + cellSize, ColorUtil.withAlpha(-16777216, 0.4));
                     }
                  }
               }

               if (playerCellX >= 0 && playerCellX < layout.mapSize && playerCellZ >= 0 && playerCellZ < layout.mapSize) {
                  int dotX = x + playerCellX * cellSize + cellSize / 2;
                  int dotY = y + playerCellZ * cellSize + cellSize / 2;
                  ctx.method_25294(dotX - 2, dotY - 2, dotX + 2, dotY + 2, -1);
                  ctx.method_25294(dotX - 1, dotY - 1, dotX + 1, dotY + 1, -65536);
               }

               ctx.method_51433(BagelClient.MC.field_1772, layout.displayName, x, y - 11, ColorUtil.withAlpha(ClickGui.TEXT, 0.95), false);
               if (this.legend.isChecked()) {
                  int legendY = y + gridPixelSize + 6;
                  int legendX = x;

                  for (int i = 0; i < layout.typeNames.length && i < layout.typeColors.length; i++) {
                     int color = layout.typeColors[i];
                     ctx.method_25294(legendX, legendY, legendX + 8, legendY + 8, 0xFF000000 | color & 16777215);
                     ctx.method_51433(
                        BagelClient.MC.field_1772, layout.typeNames[i], legendX + 11, legendY + 1, ColorUtil.withAlpha(ClickGui.TEXT, 0.85), false
                     );
                     legendX += 11 + BagelClient.MC.field_1772.method_1727(layout.typeNames[i]) + 6;
                  }

                  int legendRows = 1;
                  int totalH = gridPixelSize + 6 + legendRows * 14;
                  this.registerBounds(x - 4, y - 14, gridPixelSize + 8, totalH + 4);
               } else {
                  this.registerBounds(x - 4, y - 14, gridPixelSize + 8, gridPixelSize + 4 + 14);
               }
            }
         }
      }
   }
}
