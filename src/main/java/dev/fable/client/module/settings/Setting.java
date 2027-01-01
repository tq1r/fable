package dev.fable.client.module.settings;

public abstract class Setting {
   private final String name;
   private final String description;

   public Setting(String name, String description) {
      this.name = name;
      this.description = description;
   }

   public String getName() {
      return this.name;
   }

   public String getDescription() {
      return this.description;
   }

   public int getHeight() {
      return 16;
   }

   public abstract String save();

   public abstract void load(String var1);
}
