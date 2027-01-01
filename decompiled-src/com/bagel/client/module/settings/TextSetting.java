package com.bagel.client.module.settings;

public final class TextSetting extends Setting {
   private String value;
   private final int maxLength;

   public TextSetting(String name, String description, String defaultValue) {
      this(name, description, defaultValue, 512);
   }

   public TextSetting(String name, String description, String defaultValue, int maxLength) {
      super(name, description);
      this.maxLength = maxLength;
      this.value = defaultValue == null ? "" : defaultValue;
   }

   public String getValue() {
      return this.value;
   }

   public void setValue(String value) {
      if (value == null) {
         this.value = "";
      } else {
         if (value.length() > this.maxLength) {
            value = value.substring(0, this.maxLength);
         }

         this.value = value;
      }
   }

   public int getMaxLength() {
      return this.maxLength;
   }

   @Override
   public int getHeight() {
      return 32;
   }

   @Override
   public String save() {
      return this.value.replace("\\", "\\\\").replace("\n", "\\n");
   }

   @Override
   public void load(String value) {
      if (value == null) {
         this.value = "";
      } else {
         this.value = value.replace("\\n", "\n").replace("\\\\", "\\");
      }
   }
}
