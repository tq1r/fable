package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.event.WorldRenderListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.ColorSetting;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.util.ColorUtil;
import com.bagel.client.util.RenderUtils;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.MinecraftClient;

public final class SuspiciousChunks extends Module implements UpdateListener, WorldRenderListener {
   private final SliderSetting scanRadius = new SliderSetting("Scan Radius", "Chunk scan radius", 6.0, 2.0, 12.0, 1.0, " chunks");
   private final SliderSetting minScore = new SliderSetting("Min Score", "Minimum anomaly score", 5.0, 1.0, 50.0, 1.0, "");
   private final SliderSetting renderY = new SliderSetting("Y Level", "Fixed Y for highlights", -64.0, -64.0, 320.0, 1.0, "");
   private final CheckboxSetting followPlayer = new CheckboxSetting("Follow Player Y", "Use player Y instead of fixed Y", false);
   private final SliderSetting fillOpacity = new SliderSetting("Fill Opacity", "Chunk fill transparency", 60.0, 0.0, 255.0, 1.0, "");
   private final SliderSetting outlineOpacity = new SliderSetting("Outline Opacity", "Chunk outline transparency", 180.0, 0.0, 255.0, 1.0, "");
   private final CheckboxSetting showScore = new CheckboxSetting("Show Score", "Display score numbers", true);
   private final ColorSetting colorSetting = new ColorSetting("Color", "Highlight color", -2052032);
   private final Map<Long, Integer> anomalyScores = new ConcurrentHashMap<>();

   public SuspiciousChunks() {
      super("Suspicious Chunks", "Highlights chunks with hidden underground light", Category.WORLD);
      this.addSetting(this.scanRadius);
      this.addSetting(this.minScore);
      this.addSetting(this.renderY);
      this.addSetting(this.followPlayer);
      this.addSetting(this.fillOpacity);
      this.addSetting(this.outlineOpacity);
      this.addSetting(this.showScore);
      this.addSetting(this.colorSetting);
      BagelClient.EVENTS.add(UpdateListener.class, this::onUpdate);
      BagelClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
   }

   @Override
   protected void onEnable() {
      this.anomalyScores.clear();
   }

   @Override
   protected void onDisable() {
      this.anomalyScores.clear();
   }

   public void onLightDataReceived(int cx, int cz, List<byte[]> blockNibbles) {
      if (this.isEnabled()) {
         long key = chunkKey(cx, cz);
         int score = 0;
         if (blockNibbles != null) {
            for (int s = 0; s < blockNibbles.size(); s++) {
               byte[] nibbles = blockNibbles.get(s);
               if (nibbles != null && nibbles.length >= 2048) {
                  int sectionY = -4 + s;
                  if (sectionY < 0) {
                     int nonZero = 0;
                     boolean allMax = true;

                     for (byte b : nibbles) {
                        int low = b & 15;
                        int high = b >> 4 & 15;
                        if (low != 0) {
                           nonZero++;
                        }

                        if (high != 0) {
                           nonZero++;
                        }

                        if (low != 15 || high != 15) {
                           allMax = false;
                        }
                     }

                     if (allMax) {
                        score += 5;
                     } else if (nonZero >= 50) {
                        score += Math.min(nonZero / 10, 10);
                     }
                  }
               }
            }
         }

         if (score >= (int)this.minScore.getValue()) {
            this.anomalyScores.put(key, score);
         } else {
            this.anomalyScores.remove(key);
         }
      }
   }

   @Override
   public void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled()) {
         MinecraftClient mc = MinecraftClient.method_1551();
         if (mc.field_1724 != null) {
            int pcx = (int)mc.field_1724.method_23317() >> 4;
            int pcz = (int)mc.field_1724.method_23321() >> 4;
            int r = (int)this.scanRadius.getValue() + 2;
            this.anomalyScores.entrySet().removeIf(e -> {
               int cx = (int)(e.getKey() >> 32);
               int cz = (int)(e.getKey() & 4294967295L);
               return Math.abs(cx - pcx) > r || Math.abs(cz - pcz) > r;
            });
         }
      }
   }

   @Override
   public void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled()) {
         MinecraftClient mc = MinecraftClient.method_1551();
         if (mc.field_1724 != null) {
            int pcx = (int)mc.field_1724.method_23317() >> 4;
            int pcz = (int)mc.field_1724.method_23321() >> 4;
            int radius = (int)this.scanRadius.getValue();
            int minS = (int)this.minScore.getValue();
            int y = this.followPlayer.isChecked() ? (int)mc.field_1724.method_23318() : (int)this.renderY.getValue();
            int userColor = this.colorSetting.getColor();
            int fillA = (int)this.fillOpacity.getValue();
            int outlineA = (int)this.outlineOpacity.getValue();

            for (int dx = -radius; dx <= radius; dx++) {
               for (int dz = -radius; dz <= radius; dz++) {
                  int cx = pcx + dx;
                  int cz = pcz + dz;
                  long key = chunkKey(cx, cz);
                  int score = this.anomalyScores.getOrDefault(key, 0);
                  if (score >= minS) {
                     int baseX = cx << 4;
                     int baseZ = cz << 4;
                     if (fillA > 0) {
                        RenderUtils.fillChunkQuad(event.matrices, baseX, y, baseZ, ColorUtil.withAlpha(userColor, fillA));
                     }

                     if (outlineA > 0) {
                        RenderUtils.drawChunkBoundary(event.matrices, baseX, y, baseZ, ColorUtil.withAlpha(userColor, outlineA));
                     }

                     if (this.showScore.isChecked()) {
                        RenderUtils.drawWorldLabel(event.matrices, cx, cz, y + 2, String.valueOf(score), userColor);
                     }
                  }
               }
            }

            RenderUtils.flushWorldText();
         }
      }
   }

   private static long chunkKey(int cx, int cz) {
      return (long)cx << 32 | cz & 4294967295L;
   }
}
