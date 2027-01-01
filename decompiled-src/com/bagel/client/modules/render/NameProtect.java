package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.util.NameSanitizer;
import net.minecraft.class_2561;

public final class NameProtect extends Module implements UpdateListener {
   public NameProtect() {
      super("Name Protect", "Replaces your username with 'You' in chat and nametags.", Category.ESP);
      BagelClient.EVENTS.add(UpdateListener.class, this::onUpdate);
   }

   @Override
   protected void onEnable() {
      refreshOwnName();
      NameSanitizer.setProtectOwn(true);
   }

   @Override
   protected void onDisable() {
      NameSanitizer.setProtectOwn(false);
   }

   @Override
   public void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled()) {
         refreshOwnName();
      }
   }

   public static void refreshOwnName() {
      if (BagelClient.MC.field_1724 != null) {
         String current = BagelClient.MC.field_1724.method_5477().getString();
         if (!current.equals(NameSanitizer.getOwnName())) {
            NameSanitizer.setOwnName(current);
         }
      }
   }

   public static class_2561 replaceName(class_2561 original) {
      NameProtect mod = (NameProtect)BagelClient.MODULES.getByName("NameProtect");
      if (mod != null && mod.isEnabled()) {
         refreshOwnName();
      }

      return NameSanitizer.sanitizeText(original);
   }
}
