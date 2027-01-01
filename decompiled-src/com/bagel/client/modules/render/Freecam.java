package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.SliderSetting;
import net.minecraft.client.network.ClientPlayerEntity;

public final class Freecam extends Module {
   public double x;
   public double y;
   public double z;
   public float yaw;
   public float pitch;
   public double prevX;
   public double prevY;
   public double prevZ;
   public float prevYaw;
   public float prevPitch;
   private final SliderSetting speed = new SliderSetting("Speed", "Camera fly speed, in blocks per tick.", 1.0, 0.25, 5.0, 0.25, " blocks");
   private final CheckboxSetting showBody = new CheckboxSetting("Show Body", "Render your player where you left it.", true);
   private double speedMult = 1.0;
   private ClientPlayerEntity anchor;

   public Freecam() {
      super("Freecam", "Fly the camera around without moving your player.", Category.WORLD);
      this.addSetting(this.speed);
      this.addSetting(this.showBody);
      this.setDefaultKeybind(86);
      BagelClient.EVENTS.add(UpdateListener.class, this::onUpdate);
   }

   public boolean isActive() {
      return this.isEnabled() && BagelClient.MC.field_1724 != null;
   }

   public boolean shouldShowBody() {
      return this.showBody.isChecked();
   }

   public double getRenderX(float partialTicks) {
      return this.prevX + (this.x - this.prevX) * partialTicks;
   }

   public double getRenderY(float partialTicks) {
      return this.prevY + (this.y - this.prevY) * partialTicks;
   }

   public double getRenderZ(float partialTicks) {
      return this.prevZ + (this.z - this.prevZ) * partialTicks;
   }

   public float getRenderYaw(float partialTicks) {
      return this.prevYaw + (this.yaw - this.prevYaw) * partialTicks;
   }

   public float getRenderPitch(float partialTicks) {
      return this.prevPitch + (this.pitch - this.prevPitch) * partialTicks;
   }

   public void rotate(double dx, double dy) {
      this.yaw = (float)(this.yaw + dx * 0.15);
      this.pitch = (float)(this.pitch + dy * 0.15);
      this.pitch = Math.max(-90.0F, Math.min(90.0F, this.pitch));
   }

   public void adjustSpeed(double wheel) {
      this.speedMult = Math.max(0.25, Math.min(8.0, this.speedMult * (wheel > 0.0 ? 1.25 : 0.8)));
   }

   @Override
   protected void onEnable() {
      this.speedMult = 1.0;
      this.anchor = null;
   }

   @Override
   protected void onDisable() {
      this.anchor = null;
   }

   private void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isActive()) {
         ClientPlayerEntity player = BagelClient.MC.field_1724;
         if (this.anchor != player) {
            this.anchor = player;
            this.x = player.method_23317();
            this.y = player.method_23320();
            this.z = player.method_23321();
            this.yaw = player.method_36454();
            this.pitch = player.method_36455();
            this.prevX = this.x;
            this.prevY = this.y;
            this.prevZ = this.z;
            this.prevYaw = this.yaw;
            this.prevPitch = this.pitch;
         }

         this.prevX = this.x;
         this.prevY = this.y;
         this.prevZ = this.z;
         this.prevYaw = this.yaw;
         this.prevPitch = this.pitch;
         if (BagelClient.MC.field_1755 == null) {
            boolean forward = BagelClient.MC.field_1690.field_1894.method_1434();
            boolean backward = BagelClient.MC.field_1690.field_1881.method_1434();
            boolean left = BagelClient.MC.field_1690.field_1913.method_1434();
            boolean right = BagelClient.MC.field_1690.field_1849.method_1434();
            boolean up = BagelClient.MC.field_1690.field_1903.method_1434();
            boolean down = BagelClient.MC.field_1690.field_1832.method_1434();
            double fwd = (forward ? 1 : 0) - (backward ? 1 : 0);
            double side = (right ? 1 : 0) - (left ? 1 : 0);
            double vert = (up ? 1 : 0) - (down ? 1 : 0);
            if (fwd != 0.0 && side != 0.0) {
               fwd *= 0.7071;
               side *= 0.7071;
            }

            double move = this.speed.getValue() * this.speedMult;
            float rad = (float)Math.toRadians(this.yaw);
            double fx = -Math.sin(rad);
            double fz = Math.cos(rad);
            double rx = -Math.cos(rad);
            double rz = -Math.sin(rad);
            this.x += (fx * fwd + rx * side) * move;
            this.z += (fz * fwd + rz * side) * move;
            this.y += vert * move;
            if (BagelClient.MC.field_1687 != null) {
               int bottomY = BagelClient.MC.field_1687.method_31607();
               int topY = bottomY + BagelClient.MC.field_1687.method_31605();
               this.y = Math.max(bottomY - 16.0, Math.min(topY + 64.0, this.y));
            }
         }
      }
   }

   public static Freecam get() {
      return (Freecam)BagelClient.MODULES.getByName("Freecam");
   }
}
