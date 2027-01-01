package dev.fable.client.module.settings;

public final class CheckboxSetting extends Setting {
   private boolean checked;

   public CheckboxSetting(String name, String description, boolean checked) {
      super(name, description);
      this.checked = checked;
   }

   public boolean isChecked() {
      return this.checked;
   }

   public void setChecked(boolean checked) {
      this.checked = checked;
   }

   public void toggle() {
      this.checked = !this.checked;
   }

   @Override
   public String save() {
      return String.valueOf(this.checked);
   }

   @Override
   public void load(String value) {
      if ("true".equals(value)) {
         this.checked = true;
      } else if ("false".equals(value)) {
         this.checked = false;
      }
   }
}
