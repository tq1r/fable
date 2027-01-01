package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.WorldRenderListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CycleSetting;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.theme.ColorAnimSettings;
import com.bagel.client.theme.ColorMode;
import com.bagel.client.theme.ColorModeContext;
import com.bagel.client.theme.ThemeManager;
import com.bagel.client.util.RenderUtils;
import java.util.ArrayList;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;

public final class ItemESP extends Module {
   private final CycleSetting style = new CycleSetting("Style", "Boxes, tracers, or both.", new String[]{"Boxes", "Tracers", "Both"}, 0);
   private final SliderSetting distance = new SliderSetting("Distance", "How far away items are highlighted.", 48.0, 8.0, 128.0, 4.0, " blocks");
   private final CycleSetting tracerColor = new CycleSetting(
      "Tracer Color",
      "Legacy color of the tracer lines (only used when ESP Color Mode = Static).",
      new String[]{"Default", "White", "Red", "Orange", "Yellow", "Green", "Aqua", "Blue", "Purple", "Pink", "Rainbow"},
      0
   );
   private final ColorAnimSettings anim = new ColorAnimSettings("ESP");
   private final ColorModeContext animContext = new ColorModeContext();

   public ItemESP() {
      super("Item ESP", "Outlines dropped items through walls.", Category.ESP);
      this.addSetting(this.style);
      this.addSetting(this.distance);
      this.addSetting(this.tracerColor);
      this.anim.addSettingsTo(this);
      BagelClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
   }

   private void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null && BagelClient.MC.field_1687 != null) {
         ArrayList<ItemEntity> items = new ArrayList<>();
         double maxDistSq = this.distance.getValue() * this.distance.getValue();
         double px = BagelClient.MC.field_1724.method_23317();
         double py = BagelClient.MC.field_1724.method_23318();
         double pz = BagelClient.MC.field_1724.method_23321();

         for (Entity entity : BagelClient.MC.field_1687.method_18112()) {
            double dz;
            double dy;
            double dx;
            ItemEntity item;
            if (entity instanceof ItemEntity
               && (item = (ItemEntity)entity).method_5805()
               && !((dx = item.method_23317() - px) * dx + (dy = item.method_23318() - py) * dy + (dz = item.method_23321() - pz) * dz > maxDistSq)) {
               items.add(item);
            }
         }

         if (!items.isEmpty()) {
            float partialTicks = event.partialTicks;
            long renderTimeMs = System.currentTimeMillis();
            int themeAccent = ThemeManager.getAccent();
            ColorModeContext ctx = this.anim.buildContext(this.animContext, renderTimeMs, themeAccent);
            boolean animated = this.anim.getMode() != ColorMode.STATIC;
            if (this.style.isSelected("Boxes") || this.style.isSelected("Both")) {
               if (animated) {
                  RenderUtils.drawItemBoxesAnimated(event.matrices, items, partialTicks, ctx, this.anim.getMode());
               } else {
                  RenderUtils.drawItemBoxes(event.matrices, items, partialTicks);
               }
            }

            if (this.style.isSelected("Tracers") || this.style.isSelected("Both")) {
               if (animated) {
                  RenderUtils.drawItemTracersAnimated(event.matrices, items, partialTicks, ctx, this.anim.getMode());
               } else {
                  RenderUtils.drawItemTracers(event.matrices, items, partialTicks);
               }
            }
         }
      }
   }

   public CycleSetting getTracerColor() {
      return this.tracerColor;
   }
}
