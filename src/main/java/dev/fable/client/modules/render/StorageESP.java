package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.event.UpdateListener;
import dev.fable.client.event.WorldRenderListener;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CheckboxSetting;
import dev.fable.client.module.settings.CycleSetting;
import dev.fable.client.module.settings.SliderSetting;
import dev.fable.client.theme.ColorAnimSettings;
import dev.fable.client.theme.ColorMode;
import dev.fable.client.theme.ColorModeContext;
import dev.fable.client.theme.ThemeManager;
import dev.fable.client.util.RenderUtils;
import dev.fable.client.world.evidence.Evidence;
import dev.fable.client.world.evidence.EvidenceEngine;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;

public final class StorageESP extends Module implements UpdateListener {
   private static final Set<Block> STORAGE_BLOCKS = Set.of(
      Blocks.CHEST,
      Blocks.TRAPPED_CHEST,
      Blocks.BARREL,
      Blocks.ENDER_CHEST,
      Blocks.HOPPER,
      Blocks.DISPENSER,
      Blocks.DROPPER,
      Blocks.FURNACE,
      Blocks.BLAST_FURNACE,
      Blocks.SMOKER,
      Blocks.BREWING_STAND
   );
   private static final Set<Block> MACHINE_BLOCKS = Set.of(
      Blocks.FURNACE,
      Blocks.BLAST_FURNACE,
      Blocks.SMOKER,
      Blocks.HOPPER,
      Blocks.DISPENSER,
      Blocks.DROPPER,
      Blocks.BREWING_STAND
   );
   private final CycleSetting style = new CycleSetting("Style", "Boxes, tracers, or both.", new String[]{"Boxes", "Tracers", "Both"}, 2);
   private final SliderSetting distance = new SliderSetting("Distance", "How far away storage is highlighted.", 96.0, 16.0, 256.0, 8.0, " blocks");
   private final CheckboxSetting spawners = new CheckboxSetting("Spawners", "Highlight mob spawners - dungeons and farms.", true);
   private final CheckboxSetting beds = new CheckboxSetting("Beds", "Highlight beds - someone sleeps here.", true);
   private final CheckboxSetting machines = new CheckboxSetting("Machines", "Highlight furnaces, hoppers and dispensers too.", true);
   private List<StorageESP.StorageEntry> entries = new ArrayList<>();
   private static final int SCAN_INTERVAL_TICKS = 20;
   private int scanTickCounter = 0;
   private final CycleSetting tracerColor = new CycleSetting(
      "Tracer Color",
      "Legacy color of the tracer lines (only used when ESP Color Mode = Static).",
      new String[]{"Default", "White", "Red", "Orange", "Yellow", "Green", "Aqua", "Blue", "Purple", "Pink", "Rainbow"},
      0
   );
   private final ColorAnimSettings anim = new ColorAnimSettings("ESP");
   private final ColorModeContext animContext = new ColorModeContext();

   public StorageESP() {
      super("Storage ESP", "Outlines chests, spawners, beds and machines through walls.", Category.ESP);
      this.addSetting(this.style);
      this.addSetting(this.distance);
      this.addSetting(this.spawners);
      this.addSetting(this.beds);
      this.addSetting(this.machines);
      this.addSetting(this.tracerColor);
      this.anim.addSettingsTo(this);
      FableClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
      FableClient.EVENTS.add(UpdateListener.class, this::onUpdate);
   }

   @Override
   public void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled() && FableClient.MC.player != null && FableClient.MC.world != null) {
         this.scanTickCounter++;
         if (this.scanTickCounter >= 20) {
            this.scanTickCounter = 0;
            this.rescan();
         }
      }
   }

   @Override
   public void onEnable() {
      this.scanTickCounter = 20;
   }

   @Override
   public void onDisable() {
      this.entries.clear();
      this.scanTickCounter = 0;
   }

   private void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && FableClient.MC.player != null && FableClient.MC.world != null) {
         if (!this.entries.isEmpty()) {
            ArrayList<StorageESP.StorageEntry> visible = new ArrayList<>();
            double maxDistSq = this.distance.getValue() * this.distance.getValue();
            double px = FableClient.MC.player.getX();
            double py = FableClient.MC.player.getY();
            double pz = FableClient.MC.player.getZ();

            for (StorageESP.StorageEntry entry : this.entries) {
               double dx = entry.pos.getX() + 0.5 - px;
               double dy = entry.pos.getY() + 0.5 - py;
               double dz = entry.pos.getZ() + 0.5 - pz;
               double distanceSq = dx * dx + dy * dy + dz * dz;
               if (!(distanceSq > maxDistSq)) {
                  visible.add(entry);
               }
            }

            if (!visible.isEmpty()) {
               long renderTimeMs = System.currentTimeMillis();
               int themeAccent = ThemeManager.getAccent();
               ColorModeContext ctx = this.anim.buildContext(this.animContext, renderTimeMs, themeAccent);
               boolean animated = this.anim.getMode() != ColorMode.STATIC;
               if (this.style.isSelected("Boxes") || this.style.isSelected("Both")) {
                  if (animated) {
                     RenderUtils.drawStorageBoxesAnimated(event.matrices, visible, ctx, this.anim.getMode());
                  } else {
                     RenderUtils.drawStorageBoxes(event.matrices, visible);
                  }
               }

               if (this.style.isSelected("Tracers") || this.style.isSelected("Both")) {
                  if (animated) {
                     RenderUtils.drawStorageTracersAnimated(event.matrices, visible, ctx, this.anim.getMode());
                  } else {
                     RenderUtils.drawStorageTracers(event.matrices, visible);
                  }
               }
            }
         }
      }
   }

   public int getColor(StorageESP.StorageEntry entry) {
      if (entry.highValue) {
         return this.fade(1.0F, 0.77F, 0.26F);
      }

      if (entry.bed) {
         return this.fade(0.61F, 0.42F, 1.0F, 0.8F);
      }

      if (entry.spawner) {
         return this.fade(1.0F, 0.45F, 0.15F, 0.8F);
      }

      double dx = entry.pos.getX() + 0.5 - FableClient.MC.player.getX();
      double dz = entry.pos.getZ() + 0.5 - FableClient.MC.player.getZ();
      double dist = Math.sqrt(dx * dx + dz * dz);
      float f = (float)Math.min(1.0, dist / this.distance.getValue());
      return this.fade(f, 1.0F - f, 0.35F);
   }

   private int fade(float r, float g, float b) {
      return this.fade(r, g, b, 0.67F);
   }

   private int fade(float r, float g, float b, float alpha) {
      return (int)(alpha * 255.0F) << 24 | (int)(r * 255.0F) << 16 | (int)(g * 255.0F) << 8 | (int)(b * 255.0F);
   }

   private void rescan() {
      ArrayList<StorageESP.StorageEntry> fresh = new ArrayList<>();
      EvidenceEngine engine = EvidenceEngine.getInstance();
      boolean useCache = engine.isActive();
      if (useCache) {
         double maxDistSq = this.distance.getValue() * this.distance.getValue();
         double px = FableClient.MC.player.getX();
         double py = FableClient.MC.player.getY();
         double pz = FableClient.MC.player.getZ();
         Iterator var12 = engine.getStorageEvidence().iterator();

         label134:
         while (true) {
            Evidence ev;
            Block block;
            while (true) {
               if (!var12.hasNext()) {
                  break label134;
               }

               ev = (Evidence)var12.next();
               double dx = ev.x + 0.5 - px;
               double dy = ev.y + 0.5 - py;
               double dz = ev.z + 0.5 - pz;
               if (!(dx * dx + dy * dy + dz * dz > maxDistSq)) {
                  try {
                     block = FableClient.MC.world.getBlockState(new BlockPos(ev.x, ev.y, ev.z)).getBlock();
                     break;
                  } catch (Exception e) {
                  }
               }
            }

            boolean spawner = block == Blocks.SPAWNER && this.spawners.isChecked();
            boolean bed = block instanceof BedBlock && this.beds.isChecked();
            boolean isMachine = MACHINE_BLOCKS.contains(block);
            if ((!isMachine || this.machines.isChecked()) && (isStorage(block) || spawner || bed)) {
               fresh.add(new StorageESP.StorageEntry(new BlockPos(ev.x, ev.y, ev.z), isHighValue(block), spawner, bed));
            }
         }
      }

      int radius = (int)Math.ceil(this.distance.getValue() / 16.0) + 1;
      int px = FableClient.MC.player.getBlockX() >> 4;
      int pz = FableClient.MC.player.getBlockZ() >> 4;
      HashSet<Long> seenPositions = new HashSet<>();

      for (StorageESP.StorageEntry se : fresh) {
         seenPositions.add(se.pos.asLong());
      }

      for (int cx = px - radius; cx <= px + radius; cx++) {
         for (int cz = pz - radius; cz <= pz + radius; cz++) {
            if (FableClient.MC.world.getChunk(cx, cz, ChunkStatus.FULL, false) instanceof WorldChunk chunk2) {
               for (BlockEntity be : chunk2.getBlockEntities().values()) {
                  Block block = be.getCachedState().getBlock();
                  if (!MACHINE_BLOCKS.contains(block) || this.machines.isChecked()) {
                     boolean spawner = block == Blocks.SPAWNER && this.spawners.isChecked();
                     boolean bed = block instanceof BedBlock && this.beds.isChecked();
                     if (isStorage(block) || spawner || bed) {
                        BlockPos pos = be.getPos();
                        if (seenPositions.add(pos.asLong())) {
                           fresh.add(new StorageESP.StorageEntry(pos, isHighValue(block), spawner, bed));
                        }
                     }
                  }
               }
            }
         }
      }

      this.entries = fresh;
   }

   private static boolean isStorage(Block block) {
      return STORAGE_BLOCKS.contains(block) || block instanceof ShulkerBoxBlock;
   }

   private static boolean isHighValue(Block block) {
      return block instanceof ShulkerBoxBlock || block == Blocks.ENDER_CHEST;
   }

   public CycleSetting getTracerColor() {
      return this.tracerColor;
   }

   public static final class StorageEntry {
      public final BlockPos pos;
      public final boolean highValue;
      public final boolean spawner;
      public final boolean bed;

      public StorageEntry(BlockPos pos, boolean highValue, boolean spawner, boolean bed) {
         this.pos = pos;
         this.highValue = highValue;
         this.spawner = spawner;
         this.bed = bed;
      }
   }
}
