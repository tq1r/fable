package com.bagel.client.modules.hud;

import com.bagel.client.BagelClient;
import com.bagel.client.event.GuiRenderListener;
import com.bagel.client.gui.HudEditor;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.util.ColorUtil;
import java.util.ArrayList;
import java.util.Comparator;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

public final class Watermark extends HudModule {
   private final long startTime = System.currentTimeMillis();
   private final CheckboxSetting showVersion = new CheckboxSetting("Version", "Show the client version in the watermark.", true);
   private final CheckboxSetting showFps = new CheckboxSetting("FPS", "Show the current FPS.", true);
   private final CheckboxSetting showActive = new CheckboxSetting("Active Modules", "List enabled modules below the brand.", true);
   private final CheckboxSetting hudModules = new CheckboxSetting("HUD Modules", "Include HUD-category modules in the list.", false);
   private static final Identifier BAGEL_WATERMARK = Identifier.method_60655("bagel-client", "textures/gui/bagel_watermark.png");
   private static final int WATERMARK_TEX_W = 128;
   private static final int WATERMARK_TEX_H = 20;
   private static final int WATERMARK_RENDER_H = 8;
   private static final int WATERMARK_RENDER_W = 51;

   public Watermark() {
      super("Watermark", "Top-left watermark showing brand, FPS, and active modules.");
      this.addSetting(this.showVersion);
      this.addSetting(this.showFps);
      this.addSetting(this.showActive);
      this.addSetting(this.hudModules);
      BagelClient.EVENTS.add(GuiRenderListener.class, this::onGuiRender);
   }

   private void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null) {
         if (!BagelClient.isDebugHudOpen()) {
            DrawContext context = event.context;
            int padX = 4;
            int headerH = 12;
            int rowH = 11;
            int bgHeader = -1290529770;
            int bgRow = -2145773026;
            int white = -2565924;
            long now = System.currentTimeMillis() - this.startTime;
            int totalEnabled = 0;
            if (this.showActive.isChecked()) {
               for (Module m : BagelClient.MODULES.getModules()) {
                  if (m != this && m.isEnabled() && (this.hudModules.isChecked() || m.getCategory() != Category.HUD)) {
                     totalEnabled++;
                  }
               }
            }

            int totalHeight = 13 + totalEnabled * 11;
            int[] _pos = this.resolvePosition(4, HudLayout.claim(HudLayout.Anchor.TOP_LEFT, totalHeight));
            int x = _pos[0];
            int y = _pos[1];
            Object rest = "";
            if (this.showVersion.isChecked()) {
               rest = (String)rest + " v1.0.0";
            }

            if (this.showFps.isChecked()) {
               rest = (String)rest + " [" + BagelClient.FPS.get() + " FPS]";
            }

            int restWidth = BagelClient.MC.field_1772.method_1727((String)rest);
            int headerWidth = 51 + restWidth + 8;
            context.method_25294(x, y, 4 + headerWidth, y + 12, -1290529770);
            context.method_25294(x, y, 6, y + 12, -5723984);
            context.method_51448().method_22903();
            int drawX = x + 4;
            int markY = y + 2;
            context.method_25290(BAGEL_WATERMARK, drawX, markY, 0.0F, 0.0F, 51, 8, 128, 20);
            drawX += 53;

            for (int i = 0; i < ((String)rest).length(); i++) {
               String letter = ((String)rest).substring(i, i + 1);
               if (letter.isBlank()) {
                  drawX += BagelClient.MC.field_1772.method_1727(" ");
               } else {
                  double pos = (i + now % 3000L / 3000.0 * ((String)rest).length()) / ((String)rest).length();
                  int color = ColorUtil.silverSweep(pos);
                  context.method_51433(BagelClient.MC.field_1772, letter, drawX, y + 2, color, false);
                  drawX += BagelClient.MC.field_1772.method_1727(letter);
               }
            }

            context.method_51448().method_22909();
            HudEditor.registerBounds(this, x, y, headerWidth, totalHeight);
            if (this.showActive.isChecked()) {
               ArrayList<Module> enabled = new ArrayList<>();

               for (Module m : BagelClient.MODULES.getModules()) {
                  if (m != this && m.isEnabled() && (this.hudModules.isChecked() || m.getCategory() != Category.HUD)) {
                     enabled.add(m);
                  }
               }

               enabled.sort(Comparator.comparing(Module::getName));
               int rowY = y + 12 + 1;

               for (Module m : enabled) {
                  String row = "> " + m.getName();
                  int rowWidth = BagelClient.MC.field_1772.method_1727(row) + 8;
                  int rowBoxW = Math.max(rowWidth, headerWidth);
                  context.method_25294(x, rowY, x + rowBoxW, rowY + 11, -2145773026);
                  context.method_51433(BagelClient.MC.field_1772, row, x + 8, rowY + 1, -2565924, false);
                  rowY += 11;
               }
            }
         }
      }
   }
}
