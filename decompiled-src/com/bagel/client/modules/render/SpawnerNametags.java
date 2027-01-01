package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.event.WorldRenderListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.util.RenderUtils;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;

public final class SpawnerNametags extends Module {
   private final SliderSetting distance = new SliderSetting("Distance", "How far to scan for spawners.", 64.0, 16.0, 256.0, 16.0, " blocks");
   private final CheckboxSetting box = new CheckboxSetting("Box", "Draw a 1-block box around each spawner.", true);
   private final CheckboxSetting ring = new CheckboxSetting("Ring", "Draw a 16-block activation radius ring.", true);
   private final CheckboxSetting label = new CheckboxSetting("Label", "Render a floating label with the mob name.", true);
   private final CheckboxSetting tracers = new CheckboxSetting("Tracers", "Draw tracer lines from camera to spawners.", false);
   private int scanCooldown = 0;
   private final List<SpawnerNametags.SpawnerEntry> spawners = new ArrayList<>();
   private final Set<Long> scannedChunks = new HashSet<>();
   private static final int RING_RADIUS = 16;
   private static final int SPAWNER_COLOR = -2052032;
   private static final int TRIAL_COLOR = -2068256;

   public SpawnerNametags() {
      super("Spawner Nametags", "Renders floating labels and rings around mob spawners.", Category.WORLD);
      this.addSetting(this.distance);
      this.addSetting(this.box);
      this.addSetting(this.ring);
      this.addSetting(this.label);
      this.addSetting(this.tracers);
      BagelClient.EVENTS.add(UpdateListener.class, this::onUpdate);
      BagelClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
   }

   @Override
   protected void onEnable() {
      this.spawners.clear();
      this.scannedChunks.clear();
      this.scanCooldown = 0;
   }

   @Override
   protected void onDisable() {
      this.spawners.clear();
      this.scannedChunks.clear();
   }

   private void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null && BagelClient.MC.field_1687 != null) {
         if (this.scanCooldown > 0) {
            this.scanCooldown--;
         } else {
            this.scanCooldown = 20;
            this.scan();
         }
      }
   }

   private void scan() {
      this.spawners.clear();
      this.scannedChunks.clear();
      int r = (int)Math.ceil(this.distance.getValue() / 16.0);
      int playerChunkX = MathHelper.method_15357(BagelClient.MC.field_1724.method_23317()) >> 4;
      int playerChunkZ = MathHelper.method_15357(BagelClient.MC.field_1724.method_23321()) >> 4;
      double maxDistSq = this.distance.getValue() * this.distance.getValue();

      for (int cx = playerChunkX - r; cx <= playerChunkX + r; cx++) {
         for (int cz = playerChunkZ - r; cz <= playerChunkZ + r; cz++) {
            long key = ChunkPos.method_8331(cx, cz);
            if (!this.scannedChunks.contains(key)) {
               this.scannedChunks.add(key);
               if (BagelClient.MC.field_1687.method_8402(cx, cz, ChunkStatus.field_12803, false) instanceof WorldChunk chunk) {
                  for (BlockEntity be : chunk.method_12214().values()) {
                     if (be instanceof MobSpawnerBlockEntity || be instanceof TrialSpawnerBlockEntity) {
                        BlockPos pos = be.method_11016();
                        double dx = pos.method_10263() + 0.5 - BagelClient.MC.field_1724.method_23317();
                        double dy = pos.method_10264() + 0.5 - BagelClient.MC.field_1724.method_23318();
                        double dz = pos.method_10260() + 0.5 - BagelClient.MC.field_1724.method_23321();
                        if (!(dx * dx + dy * dy + dz * dz > maxDistSq)) {
                           String mobName = this.getMobName(be, pos);
                           boolean isTrial = be instanceof TrialSpawnerBlockEntity;
                           this.spawners.add(new SpawnerNametags.SpawnerEntry(pos, mobName, isTrial));
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private String getMobName(BlockEntity be, BlockPos pos) {
      if (be instanceof MobSpawnerBlockEntity spawner) {
         try {
            Entity ent = spawner.method_11390().method_8283(BagelClient.MC.field_1687, pos);
            if (ent != null) {
               return ent.method_5477().getString();
            }
         } catch (Exception var5) {
         }

         return "Spawner";
      } else {
         return be instanceof TrialSpawnerBlockEntity ? "Trial Spawner" : "Spawner";
      }
   }

   private void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null) {
         for (SpawnerNametags.SpawnerEntry s : this.spawners) {
            int color = s.isTrial ? -2068256 : -2052032;
            if (this.box.isChecked()) {
               RenderUtils.renderBlockOutline(event.matrices, BagelClient.MC.field_1773.method_19418(), s.pos, color);
            }

            if (this.ring.isChecked()) {
               RenderUtils.drawWorldRing(event.matrices, s.pos.method_10263() + 0.5, s.pos.method_10264() + 0.5, s.pos.method_10260() + 0.5, 16.0, color);
            }

            if (this.label.isChecked()) {
               String title = s.mobName;
               String sub = s.isTrial ? "Trial" : "Spawner";
               RenderUtils.drawWorldCard(
                  event.matrices, s.pos.method_10263() + 0.5, s.pos.method_10264() + 2, s.pos.method_10260() + 0.5, title, sub, color, -5592406
               );
            }
         }

         if (this.label.isChecked()) {
            RenderUtils.flushWorldText();
         }
      }
   }

   private static final class SpawnerEntry {
      final BlockPos pos;
      final String mobName;
      final boolean isTrial;

      SpawnerEntry(BlockPos pos, String mobName, boolean isTrial) {
         this.pos = pos;
         this.mobName = mobName;
         this.isTrial = isTrial;
      }
   }
}
