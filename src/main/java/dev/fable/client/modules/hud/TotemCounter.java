package dev.fable.client.modules.hud;

import dev.fable.client.FableClient;
import dev.fable.client.event.GuiRenderListener;
import dev.fable.client.gui.HudEditor;
import dev.fable.client.module.settings.SliderSetting;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.client.gui.DrawContext;

public final class TotemCounter extends HudModule implements GuiRenderListener {
   private final SliderSetting scale = new SliderSetting("Scale", "Text size multiplier.", 1.0, 0.5, 3.0, 0.1, "x");

   public TotemCounter() {
      super("Totem Counter", "Shows how many Totems of Undying you have.");
      this.addSetting(this.scale);
      FableClient.EVENTS.add(GuiRenderListener.class, this);
   }

   @Override
   public void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      if (this.isEnabled() && FableClient.MC.player != null) {
         if (!FableClient.isDebugHudOpen()) {
            DrawContext ctx = event.context;
            int totems = 0;

            for (int i = 0; i < FableClient.MC.player.getInventory().size(); i++) {
               if (FableClient.MC.player.getInventory().getStack(i).getItem() == Items.TOTEM_OF_UNDYING) {
                  totems += FableClient.MC.player.getInventory().getStack(i).getCount();
               }
            }

            String text = "! Totems: " + totems;
            int color = totems == 0 ? -3839138 : (totems <= 2 ? -3561392 : -11870592);
            int[] customPos = HudEditor.getCustomPosition(this.getName());
            if (customPos == null && this.customPos.isChecked()) {
               customPos = new int[]{(int)this.posX.getValue(), (int)this.posY.getValue()};
            }

            int y;
            int x;
            if (customPos != null) {
               x = customPos[0];
               y = customPos[1];
            } else {
               x = 4;
               y = HudLayout.claim(HudLayout.Anchor.TOP_LEFT, 12);
            }

            int textWidth = FableClient.MC.textRenderer.getWidth(text);
            ctx.fill(x - 2, y - 2, x + textWidth + 2, y + 11, -2146167786);
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().scale((float)this.scale.getValue(), (float)this.scale.getValue());
            ctx.drawTextWithShadow(FableClient.MC.textRenderer, Text.literal(text), x, y, color);
            ctx.getMatrices().popMatrix();
            this.registerBounds(x - 2, y - 2, textWidth + 4, 13);
         }
      }
   }
}
