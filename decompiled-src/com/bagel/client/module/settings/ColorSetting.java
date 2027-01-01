package com.bagel.client.module.settings;

public class ColorSetting extends Setting {
   private int color;
   private final int defaultColor;

   public ColorSetting(String name, String desc, int defaultColor) {
      super(name, desc);
      this.color = defaultColor;
      this.defaultColor = defaultColor;
   }

   public int getColor() {
      return this.color;
   }

   public int getR() {
      return this.color >> 16 & 0xFF;
   }

   public int getG() {
      return this.color >> 8 & 0xFF;
   }

   public int getB() {
      return this.color & 0xFF;
   }

   public int getA() {
      return this.color >> 24 & 0xFF;
   }

   public void setColor(int c) {
      this.color = c;
   }

   @Override
   public String save() {
      return Integer.toString(this.color);
   }

   @Override
   public void load(String val) {
      try {
         this.color = Integer.parseInt(val);
      } catch (NumberFormatException e) {
         this.color = this.defaultColor;
      }
   }
}
