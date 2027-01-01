package com.bagel.client.modules.hud;

import com.bagel.client.BagelClient;
import com.bagel.client.event.GuiRenderListener;
import com.bagel.client.gui.HudEditor;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.SliderSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

public final class PingHud extends HudModule implements GuiRenderListener {
   private final SliderSetting scale = new SliderSetting("Scale", "Text size multiplier.", 1.0, 0.5, 3.0, 0.1, "x");
   private final CheckboxSetting colorCoded = new CheckboxSetting("Color coded", "Green when good, red when unplayable.", true);
   private final CheckboxSetting label = new CheckboxSetting("Label", "Show the 'Ping' prefix before the number.", false);

   public PingHud() {
      super("Ping", "Shows your latency to the server.");
      this.addSetting(this.scale);
      this.addSetting(this.colorCoded);
      this.addSetting(this.label);
      BagelClient.EVENTS.add(GuiRenderListener.class, this);
   }

   @Override
   public void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      int color = 0;
      if (this.isEnabled() && BagelClient.MC.field_1724 != null && BagelClient.MC.method_1562() != null) {
         if (!BagelClient.isDebugHudOpen()) {
            PlayerListEntry entry = BagelClient.MC.method_1562().method_2871(BagelClient.MC.field_1724.method_5667());
            if (entry != null) {
               int latency = Math.max(0, entry.method_2959());
               if (latency < 60) {
                  int n = -8399745;
               } else if (latency < 120) {
                  int n = -670398;
               } else {
                  color = latency < 240 ? -684222 : -701107;
               }

               if (!this.colorCoded.isChecked()) {
                  color = -855310;
               }

               DrawContext ctx = event.context;
               String text = (this.label.isChecked() ? "Ping " : "") + latency + " ms";
               int textWidth = BagelClient.MC.field_1772.method_1727(text);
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
                  y = HudLayout.claim(HudLayout.Anchor.TOP_RIGHT, 12);
               }

               ctx.method_25294(x - 2, y - 2, x + textWidth + 2, y + 11, -2146430956);
               ctx.method_51448().method_22903();
               ctx.method_51448().method_22905((float)this.scale.getValue(), (float)this.scale.getValue(), 1.0F);
               ctx.method_51433(BagelClient.MC.field_1772, text, x, y, color, false);
               ctx.method_51448().method_22909();
               this.registerBounds(x - 2, y - 2, textWidth + 4, 13);
            }
         }
      }
   }
}
