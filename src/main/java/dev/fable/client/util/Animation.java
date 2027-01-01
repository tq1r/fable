package dev.fable.client.util;

public final class Animation {
   private double value;
   private double target;
   private final double speed;

   public Animation(double speed) {
      this.speed = speed;
   }

   public void setTarget(double target) {
      this.target = target;
   }

   public double getTarget() {
      return this.target;
   }

   public double getValue() {
      return this.value;
   }

   public boolean isDone() {
      return Math.abs(this.value - this.target) < 0.001;
   }

   public double update(double deltaTime) {
      double factor = Math.exp(-this.speed * deltaTime);
      this.value = this.target + (this.value - this.target) * factor;
      if (Math.abs(this.value - this.target) < 0.001) {
         this.value = this.target;
      }

      return this.value;
   }

   public void jump(double value) {
      this.value = value;
      this.target = value;
   }

   public static double easeOutCubic(double t) {
      double clamped = Math.max(0.0, Math.min(1.0, t));
      double inverted = 1.0 - clamped;
      return 1.0 - inverted * inverted * inverted;
   }

   public static double easeOutBack(double t) {
      double clamped = Math.max(0.0, Math.min(1.0, t));
      double c1 = 1.70158;
      double c3 = c1 + 1.0;
      double inverted = 1.0 - clamped;
      return 1.0 + c3 * inverted * inverted * inverted - c1 * inverted * inverted;
   }
}
