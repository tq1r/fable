package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.event.UpdateListener;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CheckboxSetting;
import dev.fable.client.module.settings.SliderSetting;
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
      FableClient.EVENTS.add(UpdateListener.class, this::onUpdate);
   }

   public boolean isActive() {
      return this.isEnabled() && FableClient.MC.player != null;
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
         ClientPlayerEntity player = FableClient.MC.player;
         if (this.anchor != player) {
            this.anchor = player;
            this.x = player.getX();
            this.y = player.getEyeY();
            this.z = player.getZ();
            this.yaw = player.getYaw();
            this.pitch = player.getPitch();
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
         if (FableClient.MC.currentScreen == null) {
            boolean forward = FableClient.MC.options.forwardKey.isPressed();
            boolean backward = FableClient.MC.options.backKey.isPressed();
            boolean left = FableClient.MC.options.leftKey.isPressed();
            boolean right = FableClient.MC.options.rightKey.isPressed();
            boolean up = FableClient.MC.options.jumpKey.isPressed();
            boolean down = FableClient.MC.options.sneakKey.isPressed();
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
            if (FableClient.MC.world != null) {
               int bottomY = FableClient.MC.world.getBottomY();
               int topY = bottomY + FableClient.MC.world.getHeight();
               this.y = Math.max(bottomY - 16.0, Math.min(topY + 64.0, this.y));
            }
         }
      }
   }

   public static Freecam get() {
      return (Freecam)FableClient.MODULES.getByName("Freecam");
   }
}
