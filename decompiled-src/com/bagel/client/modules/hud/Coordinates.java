package com.bagel.client.modules.hud;

import com.bagel.client.BagelClient;
import com.bagel.client.event.GuiRenderListener;
import com.bagel.client.gui.HudEditor;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.SliderSetting;
import java.util.Optional;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.BlockPos;

public final class Coordinates extends HudModule {
   private final CheckboxSetting showBiome = new CheckboxSetting("Biome", "Show the biome you're in.", true);
   private final SliderSetting scale = new SliderSetting("Scale", "Text size multiplier.", 1.0, 0.5, 3.0, 0.1, "x");

   public Coordinates() {
      super("Coordinates", "Shows your position and the other dimension's.");
      BagelClient.EVENTS.add(GuiRenderListener.class, this::onGuiRender);
      this.addSetting(this.showBiome);
      this.addSetting(this.scale);
   }

   private void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null) {
         if (!BagelClient.isDebugHudOpen()) {
            DrawContext context = event.context;
            ClientPlayerEntity player = BagelClient.MC.field_1724;
            BlockPos pos = player.method_24515();
            String xyz = String.format("XYZ %d %s %d", pos.method_10263(), this.formatY(pos.method_10264()), pos.method_10260());
            String facing = this.getFacing(player.method_36454());
            String converted = this.getConverted(pos);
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
               y = HudLayout.claim(HudLayout.Anchor.TOP_LEFT, 24);
            }

            int lineCount = 2 + (converted != null ? 1 : 0) + (this.showBiome.isChecked() ? 1 : 0);
            int totalWidth = 0;
            totalWidth = Math.max(totalWidth, BagelClient.MC.field_1772.method_1727(xyz));
            totalWidth = Math.max(totalWidth, BagelClient.MC.field_1772.method_1727("Facing " + facing));
            if (converted != null) {
               totalWidth = Math.max(totalWidth, BagelClient.MC.field_1772.method_1727(converted));
            }

            String biome = this.showBiome.isChecked() ? this.getBiomeName(pos) : null;
            if (biome != null) {
               totalWidth = Math.max(totalWidth, BagelClient.MC.field_1772.method_1727("Biome " + biome));
            }

            this.drawLine(context, x, y, xyz, -670398);
            y += 13;
            this.drawLine(context, x, y, "Facing " + facing, -6645084);
            if (converted != null) {
               y += 13;
               this.drawLine(context, x, y, converted, -8399704);
            }

            if (biome != null) {
               y += 13;
               this.drawLine(context, x, y, "Biome " + biome, -6645084);
            }

            this.registerBounds(
               x - 2, customPos != null ? customPos[1] - 2 : HudLayout.claim(HudLayout.Anchor.TOP_LEFT, 24) - 2, totalWidth + 4, lineCount * 13 + 4
            );
         }
      }
   }

   private String formatY(int y) {
      return String.valueOf(y);
   }

   private String getFacing(float yaw) {
      float normalized = (yaw % 360.0F + 360.0F) % 360.0F;
      if (normalized >= 315.0F || normalized < 45.0F) {
         return "south";
      } else if (normalized < 135.0F) {
         return "west";
      } else {
         return normalized < 225.0F ? "north" : "east";
      }
   }

   private String getConverted(BlockPos pos) {
      ClientWorld world = BagelClient.MC.field_1687;
      if (world == null) {
         return null;
      } else {
         String dimensionKey = world.method_27983().method_29177().toString();
         if ("minecraft:the_nether".equals(dimensionKey)) {
            return String.format("To Overworld %d %d", pos.method_10263() * 8, pos.method_10260() * 8);
         } else {
            return "minecraft:overworld".equals(dimensionKey) ? String.format("To Nether %d %d", pos.method_10263() / 8, pos.method_10260() / 8) : null;
         }
      }
   }

   private void drawLine(DrawContext context, int x, int y, String text, int color) {
      int width = BagelClient.MC.field_1772.method_1727(text);
      context.method_25294(x - 2, y - 2, x + width + 2, y + 11, -2146430956);
      context.method_51448().method_22903();
      context.method_51448().method_22905((float)this.scale.getValue(), (float)this.scale.getValue(), 1.0F);
      context.method_51433(BagelClient.MC.field_1772, text, x, y, color, false);
      context.method_51448().method_22909();
   }

   private String getBiomeName(BlockPos pos) {
      ClientWorld world = BagelClient.MC.field_1687;
      if (world == null) {
         return null;
      }

      Optional key = world.method_23753(pos).method_40230();
      return key.isEmpty() ? null : this.prettify(((RegistryKey)key.get()).method_29177().method_12832());
   }

   private String prettify(String path) {
      String[] words = path.replace('_', ' ').split(" ");
      StringBuilder out = new StringBuilder();

      for (String word : words) {
         if (!word.isEmpty()) {
            if (out.length() > 0) {
               out.append(' ');
            }

            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
         }
      }

      return out.length() == 0 ? null : out.toString();
   }
}
