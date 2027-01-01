package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.event.WorldRenderListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.util.RenderUtils;
import com.bagel.client.world.evidence.ChunkEvidenceResult;
import com.bagel.client.world.evidence.Evidence;
import com.bagel.client.world.evidence.EvidenceEngine;
import com.bagel.client.world.evidence.EvidenceType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;

public final class LightFinder extends Module implements UpdateListener, WorldRenderListener {
   private final SliderSetting minLuminance = new SliderSetting("Min Light", "Minimum luminance", 7.0, 1.0, 15.0, 1.0, "");
   private final SliderSetting minY = new SliderSetting("Max Depth", "Minimum Y to scan", -64.0, -64.0, 320.0, 1.0, "");
   private final SliderSetting maxY = new SliderSetting("Min Depth", "Maximum Y to flag", 0.0, -64.0, 320.0, 1.0, "");
   private final CheckboxSetting showMarkers = new CheckboxSetting("Show Markers", "Render light positions", true);
   private final CheckboxSetting undergroundOnly = new CheckboxSetting("Underground Only", "Only flag below Y=0", true);
   private final CheckboxSetting contextual = new CheckboxSetting("Contextual", "Boost lights near storage/workstations", true);
   private final List<LightFinder.LightHit> lightPositions = new ArrayList<>();
   private int scanCooldown = 0;

   public LightFinder() {
      super("Light Finder", "Find artificial light (consumes Evidence Engine cache)", Category.WORLD);
      this.addSetting(this.minLuminance);
      this.addSetting(this.minY);
      this.addSetting(this.maxY);
      this.addSetting(this.showMarkers);
      this.addSetting(this.undergroundOnly);
      this.addSetting(this.contextual);
      BagelClient.EVENTS.add(UpdateListener.class, this::onUpdate);
      BagelClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
   }

   @Override
   public void onEnable() {
      this.scanCooldown = 0;
      this.lightPositions.clear();
      EvidenceEngine engine = EvidenceEngine.getInstance();
      if (!engine.isActive()) {
         engine.enable();
      }
   }

   @Override
   public void onDisable() {
      this.lightPositions.clear();
   }

   @Override
   public void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled()) {
         MinecraftClient mc = MinecraftClient.method_1551();
         if (mc.field_1724 != null && mc.field_1687 != null) {
            this.scanCooldown++;
            if (this.scanCooldown >= 60) {
               this.scanCooldown = 0;
               EvidenceEngine engine = EvidenceEngine.getInstance();
               if (engine.isActive()) {
                  List<Evidence> cachedLights = engine.getLightEvidence();
                  Set<Long> seenPositions = new HashSet<>();
                  this.lightPositions.clear();

                  for (Evidence ev : cachedLights) {
                     if (ev.y >= (int)this.minY.getValue() && ev.y <= (int)this.maxY.getValue() && (!this.undergroundOnly.isChecked() || ev.y < 0)) {
                        long key = posKey(ev.x, ev.y, ev.z);
                        if (seenPositions.add(key)) {
                           this.lightPositions
                              .add(new LightFinder.LightHit(ev.x, ev.y, ev.z, ev.weight, ev.description, this.computeContextScore(ev, cachedLights)));
                        }
                     }
                  }

                  if (mc.field_1724 != null) {
                     int pcx = MathHelper.method_15357(mc.field_1724.method_23317()) >> 4;
                     int pcz = MathHelper.method_15357(mc.field_1724.method_23321()) >> 4;
                     int radius = 3;

                     for (int dx = -radius; dx <= radius; dx++) {
                        for (int dz = -radius; dz <= radius; dz++) {
                           int cx = pcx + dx;
                           int cz = pcz + dz;
                           if (mc.field_1687.method_8402(cx, cz, ChunkStatus.field_12803, false) instanceof WorldChunk) {
                              ChunkEvidenceResult r = engine.getResult(cx, cz);
                              if (r != null && r.getWeightForType(EvidenceType.ARTIFICIAL_LIGHT) != 0) {
                                 this.stage2Scan(
                                    (WorldChunk)mc.field_1687.method_8402(cx, cz, ChunkStatus.field_12803, false), cx, cz, seenPositions, mc.field_1687
                                 );
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void stage2Scan(WorldChunk chunk, int cx, int cz, Set<Long> seenPositions, ClientWorld world) {
      int baseX = cx << 4;
      int baseZ = cz << 4;
      int minLum = (int)this.minLuminance.getValue();
      int minYP = (int)this.minY.getValue();
      int maxYP = (int)this.maxY.getValue();
      int bottomY = world.method_31607();
      int topY = bottomY + world.method_31605();
      String dim = EvidenceEngine.getInstance().getCurrentDimension();

      for (int x = 0; x < 16; x++) {
         for (int z = 0; z < 16; z++) {
            for (int y = Math.max(minYP, bottomY); y <= Math.min(maxYP, topY - 1); y++) {
               BlockPos pos = new BlockPos(baseX + x, y, baseZ + z);
               BlockState state = chunk.method_8320(pos);
               int luminance = state.method_26213();
               if (luminance >= minLum) {
                  Block block = state.method_26204();
                  if (!EvidenceEngine.isNaturalLight(block) && (!this.undergroundOnly.isChecked() || y < 0)) {
                     long key = posKey(pos.method_10263(), pos.method_10264(), pos.method_10260());
                     if (seenPositions.add(key)) {
                        if (this.lightPositions.size() >= 500) {
                           return;
                        }

                        this.lightPositions
                           .add(
                              new LightFinder.LightHit(
                                 pos.method_10263(),
                                 pos.method_10264(),
                                 pos.method_10260(),
                                 2,
                                 "Light " + luminance,
                                 this.computeContextScore(
                                    new Evidence(EvidenceType.ARTIFICIAL_LIGHT, pos.method_10263(), pos.method_10264(), pos.method_10260(), cx, cz, dim, 2, ""),
                                    Collections.emptyList()
                                 )
                              )
                           );
                     }
                  }
               }
            }
         }
      }
   }

   private int computeContextScore(Evidence light, List<Evidence> allLights) {
      if (!this.contextual.isChecked()) {
         return light.weight;
      }

      int nearbyLights = 0;
      int nearbyStorage = 0;
      int nearbyWorkstation = 0;

      for (Evidence other : allLights) {
         if (other != light) {
            double dx = other.x - light.x;
            double dy = other.y - light.y;
            double dz = other.z - light.z;
            if (!(dx * dx + dy * dy + dz * dz > 1024.0)) {
               if (other.type == EvidenceType.ARTIFICIAL_LIGHT) {
                  nearbyLights++;
               } else if (other.type == EvidenceType.STORAGE) {
                  nearbyStorage++;
               } else if (other.type == EvidenceType.WORKSTATION) {
                  nearbyWorkstation++;
               }
            }
         }
      }

      int score = light.weight;
      if (nearbyLights >= 1) {
         score += 2;
      }

      if (nearbyLights >= 3) {
         score += 2;
      }

      if (nearbyStorage >= 1) {
         score += 3;
      }

      if (nearbyWorkstation >= 1) {
         score += 2;
      }

      return score;
   }

   @Override
   public void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && this.showMarkers.isChecked()) {
         for (LightFinder.LightHit hit : this.lightPositions) {
            BlockPos pos = new BlockPos(hit.x, hit.y, hit.z);
            int r = Math.min(255, 240 + hit.contextScore * 4);
            int g = Math.max(128, 187 - hit.contextScore * 8);
            int b = Math.max(32, 36 - hit.contextScore * 4);
            int alpha = 192;
            int color = alpha << 24 | r << 16 | g << 8 | b;
            RenderUtils.drawFilledAndOutlinedBox(event.matrices, null, pos, color);
         }
      }
   }

   private static long posKey(int x, int y, int z) {
      return (long)(x & 67108863) << 38 | (long)(z & 67108863) << 12 | y & 4095;
   }

   private static final class LightHit {
      final int x;
      final int y;
      final int z;
      final int weight;
      final String description;
      final int contextScore;

      LightHit(int x, int y, int z, int weight, String description, int contextScore) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.weight = weight;
         this.description = description;
         this.contextScore = contextScore;
      }
   }
}
