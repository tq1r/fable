package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.event.GuiRenderListener;
import dev.fable.client.event.UpdateListener;
import dev.fable.client.event.WorldRenderListener;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CheckboxSetting;
import dev.fable.client.module.settings.SliderSetting;
import dev.fable.client.toast.Toast;
import dev.fable.client.util.RenderUtils;
import dev.fable.client.world.evidence.CandidateZone;
import dev.fable.client.world.evidence.EvidenceEngine;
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
      FableClient.EVENTS.add(UpdateListener.class, this::onUpdate);
      FableClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
      FableClient.EVENTS.add(GuiRenderListener.class, this::onGuiRender);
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
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.world != null) {
            EvidenceEngine engine = EvidenceEngine.getInstance();
            engine.setScanRange((int)this.scanRange.getValue());
            engine.setMergeDistance((int)this.mergeDistance.getValue());
            engine.setMinCandidateScore((int)this.minScore.getValue());
            engine.tick(mc.world);
            if (this.alerts.isChecked()) {
               List<CandidateZone> candidates = engine.getCandidates();
               if (candidates.size() > this.lastCandidateCount) {
                  CandidateZone newest = candidates.get(candidates.size() - 1);
                  if (newest.score >= (int)this.minScore.getValue() && FableClient.TOASTS != null) {
                     int dist = mc.player != null
                        ? (int)Math.sqrt(
                           Math.pow(newest.centerX - mc.player.getX(), 2.0) + Math.pow(newest.centerZ - mc.player.getZ(), 2.0)
                        )
                        : 0;
                     FableClient.TOASTS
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
         MinecraftClient mc = MinecraftClient.getInstance();
         EvidenceEngine engine = EvidenceEngine.getInstance();
         List<CandidateZone> candidates = engine.getCandidates();
         if (!candidates.isEmpty()) {
            int panelX = ctx.getScaledWindowWidth() - 220;
            int panelY = 4;
            int panelW = 210;
            int rowH = 28;
            int headerH = 30;
            int maxRows = Math.min(5, candidates.size());
            int panelH = headerH + maxRows * rowH + 4;
            ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, -670429936);
            ctx.fill(panelX, panelY, panelX + 2, panelY + panelH, -858940);
            ctx.drawTextWithShadow(mc.textRenderer, "Base Finder", panelX + 8, panelY + 6, -858940);
            ctx.drawTextWithShadow(mc.textRenderer, candidates.size() + " candidates | Q:" + engine.getQueueSize(), panelX + 8, panelY + 18, -9208960);

            for (int i = 0; i < maxRows; i++) {
               CandidateZone c = candidates.get(i);
               if (c.score >= (int)this.minScore.getValue()) {
                  int y = panelY + headerH + i * rowH;
                  int color = c.getColor();
                  ctx.drawTextWithShadow(mc.textRenderer, c.getLabel(), panelX + 8, y, color);
                  ctx.drawTextWithShadow(mc.textRenderer, "Score: " + c.score, panelX + 8, y + 11, -4871534);
                  String coords = (int)c.centerX + " " + (int)c.centerY + " " + (int)c.centerZ;
                  if (mc.player != null) {
                     int dist = (int)Math.sqrt(
                        Math.pow(c.centerX - mc.player.getX(), 2.0) + Math.pow(c.centerZ - mc.player.getZ(), 2.0)
                     );
                     coords = coords + " | " + dist + "m";
                  }

                  ctx.drawTextWithShadow(mc.textRenderer, coords, panelX + 100, y + 11, -9208960);
               }
            }
         }
      }
   }
}
