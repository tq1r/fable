package com.bagel.client.modules.hud;

import com.bagel.client.BagelClient;
import com.bagel.client.event.GuiRenderListener;
import com.bagel.client.gui.HudEditor;
import com.bagel.client.module.settings.SliderSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

public final class TotemCounter extends HudModule implements GuiRenderListener {
   private final SliderSetting scale = new SliderSetting("Scale", "Text size multiplier.", 1.0, 0.5, 3.0, 0.1, "x");

   public TotemCounter() {
      super("Totem Counter", "Shows how many Totems of Undying you have.");
      this.addSetting(this.scale);
      BagelClient.EVENTS.add(GuiRenderListener.class, this);
   }

   @Override
   public void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null) {
         if (!BagelClient.isDebugHudOpen()) {
            DrawContext ctx = event.context;
            int totems = 0;

            for (int i = 0; i < BagelClient.MC.field_1724.method_31548().method_5439(); i++) {
               if (BagelClient.MC.field_1724.method_31548().method_5438(i).method_7909() == Items.field_8288) {
                  totems += BagelClient.MC.field_1724.method_31548().method_5438(i).method_7947();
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

            int textWidth = BagelClient.MC.field_1772.method_1727(text);
            ctx.method_25294(x - 2, y - 2, x + textWidth + 2, y + 11, -2146167786);
            ctx.method_51448().method_22903();
            ctx.method_51448().method_22905((float)this.scale.getValue(), (float)this.scale.getValue(), 1.0F);
            ctx.method_27535(BagelClient.MC.field_1772, Text.method_43470(text), x, y, color);
            ctx.method_51448().method_22909();
            this.registerBounds(x - 2, y - 2, textWidth + 4, 13);
         }
      }
   }
}
