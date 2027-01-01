package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.event.WorldRenderListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.CycleSetting;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.theme.ColorAnimSettings;
import com.bagel.client.theme.ColorMode;
import com.bagel.client.theme.ColorModeContext;
import com.bagel.client.theme.ThemeManager;
import com.bagel.client.util.RenderUtils;
import com.bagel.client.world.evidence.Evidence;
import com.bagel.client.world.evidence.EvidenceEngine;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.class_2244;
import net.minecraft.class_2246;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2480;
import net.minecraft.class_2586;
import net.minecraft.class_2806;
import net.minecraft.class_2818;

public final class StorageESP extends Module implements UpdateListener {
   private static final Set<class_2248> STORAGE_BLOCKS = Set.of(
      class_2246.field_10034,
      class_2246.field_10380,
      class_2246.field_16328,
      class_2246.field_10443,
      class_2246.field_10312,
      class_2246.field_10200,
      class_2246.field_10228,
      class_2246.field_10181,
      class_2246.field_16333,
      class_2246.field_16334,
      class_2246.field_10333
   );
   private static final Set<class_2248> MACHINE_BLOCKS = Set.of(
      class_2246.field_10181,
      class_2246.field_16333,
      class_2246.field_16334,
      class_2246.field_10312,
      class_2246.field_10200,
      class_2246.field_10228,
      class_2246.field_10333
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
      BagelClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
      BagelClient.EVENTS.add(UpdateListener.class, this::onUpdate);
   }

   @Override
   public void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null && BagelClient.MC.field_1687 != null) {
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
      if (this.isEnabled() && BagelClient.MC.field_1724 != null && BagelClient.MC.field_1687 != null) {
         if (!this.entries.isEmpty()) {
            ArrayList<StorageESP.StorageEntry> visible = new ArrayList<>();
            double maxDistSq = this.distance.getValue() * this.distance.getValue();
            double px = BagelClient.MC.field_1724.method_23317();
            double py = BagelClient.MC.field_1724.method_23318();
            double pz = BagelClient.MC.field_1724.method_23321();

            for (StorageESP.StorageEntry entry : this.entries) {
               double dx = entry.pos.method_10263() + 0.5 - px;
               double dy = entry.pos.method_10264() + 0.5 - py;
               double dz = entry.pos.method_10260() + 0.5 - pz;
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

      double dx = entry.pos.method_10263() + 0.5 - BagelClient.MC.field_1724.method_23317();
      double dz = entry.pos.method_10260() + 0.5 - BagelClient.MC.field_1724.method_23321();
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
         double px = BagelClient.MC.field_1724.method_23317();
         double py = BagelClient.MC.field_1724.method_23318();
         double pz = BagelClient.MC.field_1724.method_23321();
         Iterator var12 = engine.getStorageEvidence().iterator();

         label134:
         while (true) {
            Evidence ev;
            class_2248 block;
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
                     block = BagelClient.MC.field_1687.method_8320(new class_2338(ev.x, ev.y, ev.z)).method_26204();
                     break;
                  } catch (Exception e) {
                  }
               }
            }

            boolean spawner = block == class_2246.field_10260 && this.spawners.isChecked();
            boolean bed = block instanceof class_2244 && this.beds.isChecked();
            boolean isMachine = MACHINE_BLOCKS.contains(block);
            if ((!isMachine || this.machines.isChecked()) && (isStorage(block) || spawner || bed)) {
               fresh.add(new StorageESP.StorageEntry(new class_2338(ev.x, ev.y, ev.z), isHighValue(block), spawner, bed));
            }
         }
      }

      int radius = (int)Math.ceil(this.distance.getValue() / 16.0) + 1;
      int px = BagelClient.MC.field_1724.method_31477() >> 4;
      int pz = BagelClient.MC.field_1724.method_31479() >> 4;
      HashSet<Long> seenPositions = new HashSet<>();

      for (StorageESP.StorageEntry se : fresh) {
         seenPositions.add(se.pos.method_10063());
      }

      for (int cx = px - radius; cx <= px + radius; cx++) {
         for (int cz = pz - radius; cz <= pz + radius; cz++) {
            if (BagelClient.MC.field_1687.method_8402(cx, cz, class_2806.field_12803, false) instanceof class_2818 chunk2) {
               for (class_2586 be : chunk2.method_12214().values()) {
                  class_2248 block = be.method_11010().method_26204();
                  if (!MACHINE_BLOCKS.contains(block) || this.machines.isChecked()) {
                     boolean spawner = block == class_2246.field_10260 && this.spawners.isChecked();
                     boolean bed = block instanceof class_2244 && this.beds.isChecked();
                     if (isStorage(block) || spawner || bed) {
                        class_2338 pos = be.method_11016();
                        if (seenPositions.add(pos.method_10063())) {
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

   private static boolean isStorage(class_2248 block) {
      return STORAGE_BLOCKS.contains(block) || block instanceof class_2480;
   }

   private static boolean isHighValue(class_2248 block) {
      return block instanceof class_2480 || block == class_2246.field_10443;
   }

   public CycleSetting getTracerColor() {
      return this.tracerColor;
   }

   public static final class StorageEntry {
      public final class_2338 pos;
      public final boolean highValue;
      public final boolean spawner;
      public final boolean bed;

      public StorageEntry(class_2338 pos, boolean highValue, boolean spawner, boolean bed) {
         this.pos = pos;
         this.highValue = highValue;
         this.spawner = spawner;
         this.bed = bed;
      }
   }
}
