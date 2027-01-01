package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.GuiRenderListener;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.event.WorldRenderListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.toast.Toast;
import com.bagel.client.util.RenderUtils;
import com.bagel.client.world.evidence.CandidateZone;
import com.bagel.client.world.evidence.EvidenceEngine;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class BaseFinder extends Module implements UpdateListener, WorldRenderListener, GuiRenderListener {
   private final SliderSetting scanRange = new SliderSetting("Range", "Chunk scan radius", 8.0, 2.0, 16.0, 1.0, " chunks");
   private final SliderSetting minScore = new SliderSetting("Min Score", "Minimum candidate score", 15.0, 5.0, 80.0, 1.0, "");
   private final SliderSetting mergeDistance = new SliderSetting("Merge Distance", "How close candidates merge", 64.0, 16.0, 256.0, 8.0, " blocks");
   private final CheckboxSetting beacons = new CheckboxSetting("Beacons", "Render beacons in-world", true);
   private final CheckboxSetting showEvidence = new CheckboxSetting("Show Evidence", "Show evidence breakdown on cards", false);
   private final CheckboxSetting alerts = new CheckboxSetting("Alerts", "Toast on new detection", true);
   private int lastCandidateCount = 0;

   public BaseFinder() {
      super("Base Finder", "Finds player bases using the shared Evidence Engine", Category.WORLD);
      this.addSetting(this.scanRange);
      this.addSetting(this.minScore);
      this.addSetting(this.mergeDistance);
      this.addSetting(this.beacons);
      this.addSetting(this.showEvidence);
      this.addSetting(this.alerts);
      BagelClient.EVENTS.add(UpdateListener.class, this::onUpdate);
      BagelClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
      BagelClient.EVENTS.add(GuiRenderListener.class, this::onGuiRender);
   }

   @Override
   public void onEnable() {
      EvidenceEngine engine = EvidenceEngine.getInstance();
      engine.setScanRange((int)this.scanRange.getValue());
      engine.setMergeDistance((int)this.mergeDistance.getValue());
      engine.setMinCandidateScore((int)this.minScore.getValue());
      engine.enable();
   }

   @Override
   public void onDisable() {
      EvidenceEngine.getInstance().disable();
   }

   @Override
   public void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled()) {
         MinecraftClient mc = MinecraftClient.method_1551();
         if (mc.field_1687 != null) {
            EvidenceEngine engine = EvidenceEngine.getInstance();
            engine.setScanRange((int)this.scanRange.getValue());
            engine.setMergeDistance((int)this.mergeDistance.getValue());
            engine.setMinCandidateScore((int)this.minScore.getValue());
            engine.tick(mc.field_1687);
            if (this.alerts.isChecked()) {
               List<CandidateZone> candidates = engine.getCandidates();
               if (candidates.size() > this.lastCandidateCount) {
                  CandidateZone newest = candidates.get(candidates.size() - 1);
                  if (newest.score >= (int)this.minScore.getValue() && BagelClient.TOASTS != null) {
                     int dist = mc.field_1724 != null
                        ? (int)Math.sqrt(
                           Math.pow(newest.centerX - mc.field_1724.method_23317(), 2.0) + Math.pow(newest.centerZ - mc.field_1724.method_23321(), 2.0)
                        )
                        : 0;
                     BagelClient.TOASTS
                        .add(new Toast("Base detected: " + newest.getLabel(), "Score: " + newest.score + " | " + dist + " blocks away", newest.getColor()));
                  }
               }

               this.lastCandidateCount = candidates.size();
            }
         }
      }
   }

   @Override
   public void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && this.beacons.isChecked()) {
         EvidenceEngine engine = EvidenceEngine.getInstance();

         for (CandidateZone c : engine.getCandidates()) {
            if (c.score >= (int)this.minScore.getValue()) {
               int color = c.getColor();
               RenderUtils.drawBaseBeacon(event.matrices, c.centerX, c.centerY, c.centerZ, color);
               String title = c.getLabel() + " (" + c.score + ")";
               String subtitle;
               if (this.showEvidence.isChecked()) {
                  subtitle = c.getExplanation();
               } else {
                  subtitle = c.evidence.size() + " evidence | " + (int)(c.confidence * 100.0) + "% confidence";
               }

               RenderUtils.drawWorldCard(event.matrices, c.centerX, c.centerY, c.centerZ, title, subtitle, color, -4871534);
            }
         }

         RenderUtils.flushWorldText();
      }
   }

   @Override
   public void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      if (this.isEnabled()) {
         DrawContext ctx = event.context;
         MinecraftClient mc = MinecraftClient.method_1551();
         EvidenceEngine engine = EvidenceEngine.getInstance();
         List<CandidateZone> candidates = engine.getCandidates();
         if (!candidates.isEmpty()) {
            int panelX = ctx.method_51421() - 220;
            int panelY = 4;
            int panelW = 210;
            int rowH = 28;
            int headerH = 30;
            int maxRows = Math.min(5, candidates.size());
            int panelH = headerH + maxRows * rowH + 4;
            ctx.method_25294(panelX, panelY, panelX + panelW, panelY + panelH, -670429936);
            ctx.method_25294(panelX, panelY, panelX + 2, panelY + panelH, -858940);
            ctx.method_25303(mc.field_1772, "Base Finder", panelX + 8, panelY + 6, -858940);
            ctx.method_25303(mc.field_1772, candidates.size() + " candidates | Q:" + engine.getQueueSize(), panelX + 8, panelY + 18, -9208960);

            for (int i = 0; i < maxRows; i++) {
               CandidateZone c = candidates.get(i);
               if (c.score >= (int)this.minScore.getValue()) {
                  int y = panelY + headerH + i * rowH;
                  int color = c.getColor();
                  ctx.method_25303(mc.field_1772, c.getLabel(), panelX + 8, y, color);
                  ctx.method_25303(mc.field_1772, "Score: " + c.score, panelX + 8, y + 11, -4871534);
                  String coords = (int)c.centerX + " " + (int)c.centerY + " " + (int)c.centerZ;
                  if (mc.field_1724 != null) {
                     int dist = (int)Math.sqrt(
                        Math.pow(c.centerX - mc.field_1724.method_23317(), 2.0) + Math.pow(c.centerZ - mc.field_1724.method_23321(), 2.0)
                     );
                     coords = coords + " | " + dist + "m";
                  }

                  ctx.method_25303(mc.field_1772, coords, panelX + 100, y + 11, -9208960);
               }
            }
         }
      }
   }
}
