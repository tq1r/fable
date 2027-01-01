package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.event.UpdateListener;
import dev.fable.client.event.WorldRenderListener;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.SliderSetting;
import dev.fable.client.util.ColorUtil;
import dev.fable.client.util.RenderUtils;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.Camera;
import net.minecraft.client.network.ClientPlayerEntity;

public final class Trajectories extends Module implements UpdateListener {
   private final SliderSetting range = new SliderSetting("Range", "How far to predict.", 200.0, 50.0, 500.0, 25.0, " blocks");
   private List<Vec3d> cachedPoints = new ArrayList<>();
   private long lastTickUpdated = -1L;

   public Trajectories() {
      super("Trajectories", "Predicts the arc of thrown projectiles (pearls, snowballs, arrows, etc.).", Category.WORLD);
      this.addSetting(this.range);
      FableClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
      FableClient.EVENTS.add(UpdateListener.class, this::onUpdate);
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
      if (this.isEnabled() && FableClient.MC.player != null && FableClient.MC.world != null) {
         ClientPlayerEntity player = FableClient.MC.player;
         ItemStack held = player.getMainHandStack();
         if (held != null && !held.isEmpty()) {
            boolean isPearl = held.getItem() == Items.ENDER_PEARL;
            boolean isSnowball = held.getItem() == Items.SNOWBALL;
            boolean isEgg = held.getItem() == Items.EGG;
            boolean isBow = held.getItem() == Items.BOW;
            boolean isTrident = held.getItem() == Items.TRIDENT;
            boolean isPotion = held.getItem() == Items.SPLASH_POTION || held.getItem() == Items.LINGERING_POTION;
            if (!isPearl && !isSnowball && !isEgg && !isBow && !isTrident && !isPotion) {
               this.cachedPoints.clear();
            } else {
               this.cachedPoints = this.simulateTrajectory(player, isBow, isTrident, isPotion);
               this.lastTickUpdated = FableClient.MC.world.getTime();
            }
         } else {
            this.cachedPoints.clear();
         }
      } else {
         this.cachedPoints.clear();
      }
   }

   private List<Vec3d> simulateTrajectory(PlayerEntity player, boolean isBow, boolean isTrident, boolean isPotion) {
      Vec3d look = player.getRotationVec(1.0F);
      Vec3d start = new Vec3d(player.getX(), player.getEyeY(), player.getZ()).add(look.multiply(0.5));
      double velocity = 1.5;
      if (isBow) {
         int useTicks = player.getItemUseTime();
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

      Vec3d vel = look.multiply(velocity);
      double gravity = isPotion ? 0.05 : 0.03;
      if (isBow) {
         gravity = 0.05;
      }

      if (isTrident) {
         gravity = 0.01;
      }

      double drag = isPotion ? 0.94 : 0.99;
      double rangeSq = this.range.getValue() * this.range.getValue();
      ArrayList<Vec3d> points = new ArrayList<>(256);
      Vec3d pos = start;

      for (int i = 0; i < 300; i++) {
         points.add(pos);
         pos = pos.add(vel);
         vel = vel.add(0.0, -gravity, 0.0);
         vel = vel.multiply(drag);
         BlockPos bpos = BlockPos.ofFloored(pos);
         if (FableClient.MC.world.getBlockState(bpos).isSolidBlock(FableClient.MC.world, bpos)) {
            points.add(pos);
            break;
         }

         if (pos.squaredDistanceTo(start) > rangeSq) {
            break;
         }
      }

      return points;
   }

   private void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && !this.cachedPoints.isEmpty()) {
         Camera camera = FableClient.MC.gameRenderer.getCamera();
         if (camera != null) {
            int color = ColorUtil.withAlpha(Category.RENDER.getAccentColor(), 0.8);
            RenderUtils.renderTrajectory(event.matrices, camera, this.cachedPoints, color);
         }
      }
   }
}
