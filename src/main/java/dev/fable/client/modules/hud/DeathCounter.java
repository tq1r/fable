package dev.fable.client.modules.hud;

import dev.fable.client.FableClient;
import dev.fable.client.event.GuiRenderListener;
import dev.fable.client.event.UpdateListener;
import dev.fable.client.gui.HudEditor;
import dev.fable.client.module.settings.SliderSetting;
import net.minecraft.text.Text;
import net.minecraft.client.gui.DrawContext;

public final class DeathCounter extends HudModule implements GuiRenderListener, UpdateListener {
   private final SliderSetting scale = new SliderSetting("Scale", "Text size multiplier.", 1.0, 0.5, 3.0, 0.1, "x");
   private int deaths = 0;
   private boolean wasDead = false;

   public DeathCounter() {
      super("Death Counter", "Tracks deaths in the current session.");
      this.addSetting(this.scale);
      FableClient.EVENTS.add(GuiRenderListener.class, this);
      FableClient.EVENTS.add(UpdateListener.class, this);
   }

   @Override
   public void onUpdate(UpdateListener.UpdateEvent event) {
      if (FableClient.MC.player != null) {
         float hp = FableClient.MC.player.getHealth();
         if (hp <= 0.0F && !this.wasDead) {
            this.deaths++;
            this.wasDead = true;
         } else if (hp > 0.0F && this.wasDead) {
            this.wasDead = false;
         }
      }
   }

   @Override
   public void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      if (this.isEnabled() && FableClient.MC.player != null) {
         if (!FableClient.isDebugHudOpen()) {
            DrawContext ctx = event.context;
            int color = this.deaths == 0 ? -11870592 : (this.deaths < 3 ? -3561392 : -3839138);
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

            String text = "Deaths: " + this.deaths;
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
