package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.event.UpdateListener;
import dev.fable.client.event.WorldRenderListener;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.SliderSetting;
import dev.fable.client.util.ColorUtil;
import dev.fable.client.util.RenderUtils;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.Camera;

public final class TrailBreadcrumbs extends Module {
   private final SliderSetting maxPoints = new SliderSetting("Trail Length", "How many breadcrumbs to keep.", 200.0, 50.0, 500.0, 10.0, "");
   private final SliderSetting interval = new SliderSetting("Interval", "Drop a breadcrumb every N blocks moved.", 3.0, 1.0, 10.0, 0.5, " blocks");
   private final Deque<Vec3d> trail = new ArrayDeque<>();
   private Vec3d lastDrop = null;

   public TrailBreadcrumbs() {
      super("Trail Breadcrumbs", "Renders your recent path as visible breadcrumbs.", Category.WORLD);
      this.addSetting(this.maxPoints);
      this.addSetting(this.interval);
      FableClient.EVENTS.add(UpdateListener.class, this::onUpdate);
      FableClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
   }

   @Override
   protected void onEnable() {
      this.trail.clear();
      this.lastDrop = null;
   }

   private void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled() && FableClient.MC.player != null) {
         Vec3d pos = new Vec3d(
            FableClient.MC.player.getX(), FableClient.MC.player.getY(), FableClient.MC.player.getZ()
         );
         if (this.lastDrop == null || pos.distanceTo(this.lastDrop) >= this.interval.getValue()) {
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
         Camera camera = FableClient.MC.gameRenderer.getCamera();
         new Vec3d(FableClient.MC.player.getX(), FableClient.MC.player.getEyeY(), FableClient.MC.player.getZ());
         int color = ColorUtil.withAlpha(-30720, 0.6);
         ArrayList<Vec3d> points = new ArrayList<>(this.trail);
         RenderUtils.renderTrajectory(event.matrices, camera, points, color);
      }
   }
}
