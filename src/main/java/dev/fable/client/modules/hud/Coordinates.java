package dev.fable.client.modules.hud;

import dev.fable.client.FableClient;
import dev.fable.client.event.GuiRenderListener;
import dev.fable.client.gui.HudEditor;
import dev.fable.client.module.settings.CheckboxSetting;
import dev.fable.client.module.settings.SliderSetting;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.registry.RegistryKey;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.network.ClientPlayerEntity;

public final class Coordinates extends HudModule {
   private final CheckboxSetting showBiome = new CheckboxSetting("Biome", "Show the biome you're in.", true);
   private final SliderSetting scale = new SliderSetting("Scale", "Text size multiplier.", 1.0, 0.5, 3.0, 0.1, "x");

   public Coordinates() {
      super("Coordinates", "Shows your position and the other dimension's.");
      FableClient.EVENTS.add(GuiRenderListener.class, this::onGuiRender);
      this.addSetting(this.showBiome);
      this.addSetting(this.scale);
   }

   private void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      if (this.isEnabled() && FableClient.MC.player != null) {
         if (!FableClient.isDebugHudOpen()) {
            DrawContext context = event.context;
            ClientPlayerEntity player = FableClient.MC.player;
            BlockPos pos = player.getBlockPos();
            String xyz = String.format("XYZ %d %s %d", pos.getX(), this.formatY(pos.getY()), pos.getZ());
            String facing = this.getFacing(player.getYaw());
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
            totalWidth = Math.max(totalWidth, FableClient.MC.textRenderer.getWidth(xyz));
            totalWidth = Math.max(totalWidth, FableClient.MC.textRenderer.getWidth("Facing " + facing));
            if (converted != null) {
               totalWidth = Math.max(totalWidth, FableClient.MC.textRenderer.getWidth(converted));
            }

            String biome = this.showBiome.isChecked() ? this.getBiomeName(pos) : null;
            if (biome != null) {
               totalWidth = Math.max(totalWidth, FableClient.MC.textRenderer.getWidth("Biome " + biome));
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
      ClientWorld world = FableClient.MC.world;
      if (world == null) {
         return null;
      } else {
         String dimensionKey = world.getRegistryKey().getValue().toString();
         if ("minecraft:the_nether".equals(dimensionKey)) {
            return String.format("To Overworld %d %d", pos.getX() * 8, pos.getZ() * 8);
         } else {
            return "minecraft:overworld".equals(dimensionKey) ? String.format("To Nether %d %d", pos.getX() / 8, pos.getZ() / 8) : null;
         }
      }
   }

   private void drawLine(DrawContext context, int x, int y, String text, int color) {
      int width = FableClient.MC.textRenderer.getWidth(text);
      context.fill(x - 2, y - 2, x + width + 2, y + 11, -2146430956);
      context.getMatrices().pushMatrix();
      context.getMatrices().scale((float)this.scale.getValue(), (float)this.scale.getValue());
      context.drawText(FableClient.MC.textRenderer, text, x, y, color, false);
      context.getMatrices().popMatrix();
   }

   private String getBiomeName(BlockPos pos) {
      ClientWorld world = FableClient.MC.world;
      if (world == null) {
         return null;
      }

      Optional key = world.getBiome(pos).getKey();
      return key.isEmpty() ? null : this.prettify(((RegistryKey)key.get()).getValue().getPath());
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
