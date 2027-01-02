package dev.fable.client.modules.hud;

import dev.fable.client.FableClient;
import dev.fable.client.event.GuiRenderListener;
import dev.fable.client.gui.HudEditor;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CheckboxSetting;
import dev.fable.client.util.ColorUtil;
import java.util.ArrayList;
import java.util.Comparator;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.util.Identifier;
import net.minecraft.client.gui.DrawContext;

public final class Watermark extends HudModule {
   private final long startTime = System.currentTimeMillis();
   private final CheckboxSetting showVersion = new CheckboxSetting("Version", "Show the client version in the watermark.", true);
   private final CheckboxSetting showFps = new CheckboxSetting("FPS", "Show the current FPS.", true);
   private final CheckboxSetting showActive = new CheckboxSetting("Active Modules", "List enabled modules below the brand.", true);
   private final CheckboxSetting hudModules = new CheckboxSetting("HUD Modules", "Include HUD-category modules in the list.", false);
   private static final Identifier FABLE_WATERMARK = Identifier.of("fable-client", "textures/gui/fable_watermark.png");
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
      FableClient.EVENTS.add(GuiRenderListener.class, this::onGuiRender);
   }

   private void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      if (this.isEnabled() && FableClient.MC.player != null) {
         if (!FableClient.isDebugHudOpen()) {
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
               for (Module m : FableClient.MODULES.getModules()) {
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
               rest = (String)rest + " [" + FableClient.FPS.get() + " FPS]";
            }

            int restWidth = FableClient.MC.textRenderer.getWidth((String)rest);
            int headerWidth = 51 + restWidth + 8;
            context.fill(x, y, 4 + headerWidth, y + 12, -1290529770);
            context.fill(x, y, 6, y + 12, -5723984);
            context.getMatrices().pushMatrix();
            int drawX = x + 4;
            int markY = y + 2;
            context.drawTexture(RenderPipelines.GUI_TEXTURED, FABLE_WATERMARK, drawX, markY, 0.0F, 0.0F, 51, 8, 128, 20);
            drawX += 53;

            for (int i = 0; i < ((String)rest).length(); i++) {
               String letter = ((String)rest).substring(i, i + 1);
               if (letter.isBlank()) {
                  drawX += FableClient.MC.textRenderer.getWidth(" ");
               } else {
                  double pos = (i + now % 3000L / 3000.0 * ((String)rest).length()) / ((String)rest).length();
                  int color = ColorUtil.silverSweep(pos);
                  context.drawText(FableClient.MC.textRenderer, letter, drawX, y + 2, color, false);
                  drawX += FableClient.MC.textRenderer.getWidth(letter);
               }
            }

            context.getMatrices().popMatrix();
            HudEditor.registerBounds(this, x, y, headerWidth, totalHeight);
            if (this.showActive.isChecked()) {
               ArrayList<Module> enabled = new ArrayList<>();

               for (Module m : FableClient.MODULES.getModules()) {
                  if (m != this && m.isEnabled() && (this.hudModules.isChecked() || m.getCategory() != Category.HUD)) {
                     enabled.add(m);
                  }
               }

               enabled.sort(Comparator.comparing(Module::getName));
               int rowY = y + 12 + 1;

               for (Module m : enabled) {
                  String row = "> " + m.getName();
                  int rowWidth = FableClient.MC.textRenderer.getWidth(row) + 8;
                  int rowBoxW = Math.max(rowWidth, headerWidth);
                  context.fill(x, rowY, x + rowBoxW, rowY + 11, -2145773026);
                  context.drawText(FableClient.MC.textRenderer, row, x + 8, rowY + 1, -2565924, false);
                  rowY += 11;
               }
            }
         }
      }
   }
}
