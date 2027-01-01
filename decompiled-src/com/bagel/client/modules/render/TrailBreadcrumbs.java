package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.event.WorldRenderListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.util.ColorUtil;
import com.bagel.client.util.RenderUtils;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import net.minecraft.class_243;
import net.minecraft.class_4184;

public final class TrailBreadcrumbs extends Module {
   private final SliderSetting maxPoints = new SliderSetting("Trail Length", "How many breadcrumbs to keep.", 200.0, 50.0, 500.0, 10.0, "");
   private final SliderSetting interval = new SliderSetting("Interval", "Drop a breadcrumb every N blocks moved.", 3.0, 1.0, 10.0, 0.5, " blocks");
   private final Deque<class_243> trail = new ArrayDeque<>();
   private class_243 lastDrop = null;

   public TrailBreadcrumbs() {
      super("Trail Breadcrumbs", "Renders your recent path as visible breadcrumbs.", Category.WORLD);
      this.addSetting(this.maxPoints);
      this.addSetting(this.interval);
      BagelClient.EVENTS.add(UpdateListener.class, this::onUpdate);
      BagelClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
   }

   @Override
   protected void onEnable() {
      this.trail.clear();
      this.lastDrop = null;
   }

   private void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null) {
         class_243 pos = new class_243(
            BagelClient.MC.field_1724.method_23317(), BagelClient.MC.field_1724.method_23318(), BagelClient.MC.field_1724.method_23321()
         );
         if (this.lastDrop == null || pos.method_1022(this.lastDrop) >= this.interval.getValue()) {
            this.trail.addFirst(pos);
            this.lastDrop = pos;
            int max = (int)this.maxPoints.getValue();

            while (this.trail.size() > max) {
               this.trail.removeLast();
            }
         }
      }
   }

   private void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && this.trail.size() >= 2) {
         class_4184 camera = BagelClient.MC.field_1773.method_19418();
         new class_243(BagelClient.MC.field_1724.method_23317(), BagelClient.MC.field_1724.method_23320(), BagelClient.MC.field_1724.method_23321());
         int color = ColorUtil.withAlpha(-30720, 0.6);
         ArrayList<class_243> points = new ArrayList<>(this.trail);
         RenderUtils.renderTrajectory(event.matrices, camera, points, color);
      }
   }
}
