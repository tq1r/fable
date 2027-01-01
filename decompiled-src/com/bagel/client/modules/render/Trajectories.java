package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.event.WorldRenderListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.util.ColorUtil;
import com.bagel.client.util.RenderUtils;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_4184;
import net.minecraft.class_746;

public final class Trajectories extends Module implements UpdateListener {
   private final SliderSetting range = new SliderSetting("Range", "How far to predict.", 200.0, 50.0, 500.0, 25.0, " blocks");
   private List<class_243> cachedPoints = new ArrayList<>();
   private long lastTickUpdated = -1L;

   public Trajectories() {
      super("Trajectories", "Predicts the arc of thrown projectiles (pearls, snowballs, arrows, etc.).", Category.WORLD);
      this.addSetting(this.range);
      BagelClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
      BagelClient.EVENTS.add(UpdateListener.class, this::onUpdate);
   }

   @Override
   public void onEnable() {
      this.cachedPoints.clear();
      this.lastTickUpdated = -1L;
   }

   @Override
   public void onDisable() {
      this.cachedPoints.clear();
      this.lastTickUpdated = -1L;
   }

   @Override
   public void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null && BagelClient.MC.field_1687 != null) {
         class_746 player = BagelClient.MC.field_1724;
         class_1799 held = player.method_6047();
         if (held != null && !held.method_7960()) {
            boolean isPearl = held.method_7909() == class_1802.field_8634;
            boolean isSnowball = held.method_7909() == class_1802.field_8543;
            boolean isEgg = held.method_7909() == class_1802.field_8803;
            boolean isBow = held.method_7909() == class_1802.field_8102;
            boolean isTrident = held.method_7909() == class_1802.field_8547;
            boolean isPotion = held.method_7909() == class_1802.field_8436 || held.method_7909() == class_1802.field_8150;
            if (!isPearl && !isSnowball && !isEgg && !isBow && !isTrident && !isPotion) {
               this.cachedPoints.clear();
            } else {
               this.cachedPoints = this.simulateTrajectory(player, isBow, isTrident, isPotion);
               this.lastTickUpdated = BagelClient.MC.field_1687.method_8510();
            }
         } else {
            this.cachedPoints.clear();
         }
      } else {
         this.cachedPoints.clear();
      }
   }

   private List<class_243> simulateTrajectory(class_1657 player, boolean isBow, boolean isTrident, boolean isPotion) {
      class_243 look = player.method_5828(1.0F);
      class_243 start = new class_243(player.method_23317(), player.method_23320(), player.method_23321()).method_1019(look.method_1021(0.5));
      double velocity = 1.5;
      if (isBow) {
         int useTicks = player.method_6048();
         if (useTicks > 0) {
            double chargeProgress = useTicks / 20.0;
            velocity = 1.0 + Math.min(chargeProgress * 2.0, 2.0);
         } else {
            velocity = 1.0;
         }
      }

      if (isTrident) {
         velocity = 2.5;
      }

      if (isPotion) {
         velocity = 0.5;
      }

      class_243 vel = look.method_1021(velocity);
      double gravity = isPotion ? 0.05 : 0.03;
      if (isBow) {
         gravity = 0.05;
      }

      if (isTrident) {
         gravity = 0.01;
      }

      double drag = isPotion ? 0.94 : 0.99;
      double rangeSq = this.range.getValue() * this.range.getValue();
      ArrayList<class_243> points = new ArrayList<>(256);
      class_243 pos = start;

      for (int i = 0; i < 300; i++) {
         points.add(pos);
         pos = pos.method_1019(vel);
         vel = vel.method_1031(0.0, -gravity, 0.0);
         vel = vel.method_1021(drag);
         class_2338 bpos = class_2338.method_49638(pos);
         if (BagelClient.MC.field_1687.method_8320(bpos).method_26212(BagelClient.MC.field_1687, bpos)) {
            points.add(pos);
            break;
         }

         if (pos.method_1025(start) > rangeSq) {
            break;
         }
      }

      return points;
   }

   private void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && !this.cachedPoints.isEmpty()) {
         class_4184 camera = BagelClient.MC.field_1773.method_19418();
         if (camera != null) {
            int color = ColorUtil.withAlpha(Category.RENDER.getAccentColor(), 0.8);
            RenderUtils.renderTrajectory(event.matrices, camera, this.cachedPoints, color);
         }
      }
   }
}
