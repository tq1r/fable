package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.event.UpdateListener;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.util.NameSanitizer;
import net.minecraft.text.Text;

public final class NameProtect extends Module implements UpdateListener {
   public NameProtect() {
      super("Name Protect", "Replaces your username with 'You' in chat and nametags.", Category.ESP);
      FableClient.EVENTS.add(UpdateListener.class, this::onUpdate);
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
      if (FableClient.MC.player != null) {
         String current = FableClient.MC.player.getName().getString();
         if (!current.equals(NameSanitizer.getOwnName())) {
            NameSanitizer.setOwnName(current);
         }
      }
   }

   public static Text replaceName(Text original) {
      NameProtect mod = (NameProtect)FableClient.MODULES.getByName("NameProtect");
      if (mod != null && mod.isEnabled()) {
         refreshOwnName();
      }

      return NameSanitizer.sanitizeText(original);
   }
}
