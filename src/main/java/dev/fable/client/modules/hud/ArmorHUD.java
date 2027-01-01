package dev.fable.client.modules.hud;

import dev.fable.client.FableClient;
import dev.fable.client.event.GuiRenderListener;
import dev.fable.client.gui.HudEditor;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.client.gui.DrawContext;

public final class ArmorHUD extends HudModule implements GuiRenderListener {
   private static final int ICON_SIZE = 16;
   private static final int DURABILITY_BAR_H = 2;
   private static final int SPACING = 2;

   public ArmorHUD() {
      super("Armor HUD", "Shows your armor pieces and durability on screen.");
      FableClient.EVENTS.add(GuiRenderListener.class, this);
   }

   @Override
   public void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      if (this.isEnabled() && FableClient.MC.player != null) {
         DrawContext ctx = event.context;
         ItemStack[] armor = new ItemStack[]{
            FableClient.MC.player.getEquippedStack(EquipmentSlot.HEAD),
            FableClient.MC.player.getEquippedStack(EquipmentSlot.CHEST),
            FableClient.MC.player.getEquippedStack(EquipmentSlot.LEGS),
            FableClient.MC.player.getEquippedStack(EquipmentSlot.FEET),
            FableClient.MC.player.getOffHandStack()
         };
         int count = 0;

         for (ItemStack stack : armor) {
            if (!stack.isEmpty()) {
               count++;
            }
         }

         if (count != 0) {
            int totalWidth = count * 18 - 2;
            int barH = 22;
            int[] _pos = this.resolvePosition(4, HudLayout.claim(HudLayout.Anchor.TOP_LEFT, barH));
            int y = _pos[1];
            int x = _pos[0];
            ctx.fill(x - 2, y - 2, x + totalWidth + 2, y + barH, -2145642475);
            int drawX = x;

            for (ItemStack stack : armor) {
               if (!stack.isEmpty()) {
                  ctx.drawItem(stack, drawX, y, 0);
                  int maxDmg = stack.getMaxDamage();
                  if (maxDmg > 0) {
                     int dmg = stack.getDamage();
                     int remaining = maxDmg - dmg;
                     float pct = (float)remaining / maxDmg;
                     int barColor = pct > 0.5F ? -11141291 : (pct > 0.25F ? -22016 : -3839138);
                     int barY = y + 16 + 1;
                     int barFullW = 16;
                     int barFillW = (int)(barFullW * pct);
                     ctx.fill(drawX, barY, drawX + barFullW, barY + 2, -14013904);
                     if (barFillW > 0) {
                        ctx.fill(drawX, barY, drawX + barFillW, barY + 2, barColor);
                     }
                  }

                  drawX += 18;
                  HudEditor.registerBounds(this, x - 2, y - 2, totalWidth + 4, barH);
               }
            }
         }
      }
   }
}
