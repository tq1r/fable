package dev.fable.client.modules.hud;

import dev.fable.client.FableClient;
import dev.fable.client.event.GuiRenderListener;
import dev.fable.client.gui.HudEditor;
import dev.fable.client.module.settings.CheckboxSetting;
import dev.fable.client.module.settings.SliderSetting;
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
      FableClient.EVENTS.add(GuiRenderListener.class, this);
   }

   @Override
   public void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      int color = 0;
      if (this.isEnabled() && FableClient.MC.player != null && FableClient.MC.getNetworkHandler() != null) {
         if (!FableClient.isDebugHudOpen()) {
            PlayerListEntry entry = FableClient.MC.getNetworkHandler().getPlayerListEntry(FableClient.MC.player.getUuid());
            if (entry != null) {
               int latency = Math.max(0, entry.getLatency());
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
               int textWidth = FableClient.MC.textRenderer.getWidth(text);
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

               ctx.fill(x - 2, y - 2, x + textWidth + 2, y + 11, -2146430956);
               ctx.getMatrices().pushMatrix();
               ctx.getMatrices().scale((float)this.scale.getValue(), (float)this.scale.getValue());
               ctx.drawText(FableClient.MC.textRenderer, text, x, y, color, false);
               ctx.getMatrices().popMatrix();
               this.registerBounds(x - 2, y - 2, textWidth + 4, 13);
            }
         }
      }
   }
}
