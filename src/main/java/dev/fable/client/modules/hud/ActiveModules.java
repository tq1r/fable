package dev.fable.client.modules.hud;

import dev.fable.client.FableClient;
import dev.fable.client.event.GuiRenderListener;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CheckboxSetting;
import dev.fable.client.module.settings.CycleSetting;
import dev.fable.client.util.ColorUtil;
import java.util.ArrayList;
import java.util.Comparator;
import net.minecraft.client.gui.DrawContext;

public final class ActiveModules extends HudModule {
   private final CheckboxSetting background = new CheckboxSetting("Background", "Draw the dark band behind module names.", true);
   private final CycleSetting sort = new CycleSetting("Sort", "How to order the module list.", new String[]{"Width", "Alphabetical"}, 0);
   private final CheckboxSetting hudModules = new CheckboxSetting("HUD Modules", "Also list enabled HUD modules.", false);

   public ActiveModules() {
      super("Active Modules", "Lists your enabled modules in the corner.");
      this.addSetting(this.background);
      this.addSetting(this.sort);
      this.addSetting(this.hudModules);
      FableClient.EVENTS.add(GuiRenderListener.class, this::onGuiRender);
   }

   private void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      if (this.isEnabled() && !FableClient.isDebugHudOpen()) {
         DrawContext context = event.context;
         int screenWidth = FableClient.MC.getWindow().getScaledWidth();
         int totalRows = 0;

         for (Module module : FableClient.MODULES.getModules()) {
            if (module != this
               && (this.hudModules.isChecked() || module.getCategory() != Category.HUD)
               && (module.isEnabled() || !module.getHudAnimation().isDone())) {
               totalRows++;
            }
         }

         int[] _pos = this.resolvePosition(screenWidth - 4, HudLayout.claim(HudLayout.Anchor.TOP_RIGHT, totalRows * 15));
         int x = _pos[0];
         int y = _pos[1];
         ArrayList<Module> enabled = new ArrayList<>();
         ArrayList<Module> leaving = new ArrayList<>();

         for (Module module : FableClient.MODULES.getModules()) {
            if (module != this && (this.hudModules.isChecked() || module.getCategory() != Category.HUD)) {
               if (module.isEnabled()) {
                  enabled.add(module);
               } else if (!module.getHudAnimation().isDone()) {
                  leaving.add(module);
               }
            }
         }

         Comparator<Module> comparator = "Alphabetical".equals(this.sort.getSelected())
            ? Comparator.comparing(Module::getName)
            : Comparator.comparingInt(m -> -FableClient.MC.textRenderer.getWidth(m.getName()));
         enabled.sort(comparator);
         leaving.sort(comparator);
         double totalShift = 0.0;

         for (Module modulex : leaving) {
            double progress = modulex.getHudAnimation().getValue();
            int textWidth = FableClient.MC.textRenderer.getWidth(modulex.getName());
            int slide = (int)(progress * (textWidth + 12));
            int drawY = (int)(y + totalShift - progress * 14.0);
            if (drawY > y - 16 && drawY < y + 400) {
               this.drawRow(context, modulex, x, drawY, slide);
            }

            totalShift -= progress * 15.0;
         }

         double leavingSpace = Math.max(0.0, -totalShift);

         for (Module modulex : enabled) {
            double progress = modulex.getHudAnimation().getValue();
            int textWidth = FableClient.MC.textRenderer.getWidth(modulex.getName());
            int slide = (int)((1.0 - progress) * (textWidth + 12));
            int drawY = (int)(y + leavingSpace);
            if (drawY >= y - 16) {
               this.drawRow(context, modulex, x, drawY, slide);
            }

            leavingSpace += 15.0 * Math.max(0.08, progress);
         }
      }
   }

   private void drawRow(DrawContext context, Module module, int rightX, int y, int slide) {
      int textWidth = FableClient.MC.textRenderer.getWidth(module.getName());
      int drawX = rightX - textWidth + slide;
      if (this.background.isChecked()) {
         context.fill(drawX - 6, y, rightX, y + 13, -2146167786);
         context.fill(rightX - 2, y, rightX, y + 13, -5723984);
      }

      double baseTime = System.currentTimeMillis() % 3000L / 3000.0;
      double rowOffset = y * 0.015;
      double pos = baseTime + rowOffset;
      int color = ColorUtil.silverSweep(pos);
      context.drawText(FableClient.MC.textRenderer, module.getName(), drawX, y + 3, color, false);
   }
}
