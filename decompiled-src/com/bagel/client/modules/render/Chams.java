package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.WorldRenderListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.CycleSetting;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.util.ColorUtil;
import com.bagel.client.util.RenderUtils;
import java.util.ArrayList;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

public final class Chams extends Module {
   private final CycleSetting target = new CycleSetting(
      "Target", "Which entities to cham: Players, hostile mobs, or both.", new String[]{"Players", "Mobs", "Both"}, 0
   );
   private final SliderSetting range = new SliderSetting("Range", "How far away chams apply.", 64.0, 16.0, 256.0, 8.0, " blocks");
   private final CheckboxSetting throughWalls = new CheckboxSetting(
      "Through Walls", "Render chams through terrain. Disable for a softer 'highlight' effect.", true
   );
   private final CheckboxSetting showSelf = new CheckboxSetting("Show Self", "Cham yourself (useful for freecam screenshots).", false);

   public Chams() {
      super("Chams", "Renders wireframe boxes around target entities, visible through walls.", Category.VISUAL);
      this.addSetting(this.target);
      this.addSetting(this.range);
      this.addSetting(this.throughWalls);
      this.addSetting(this.showSelf);
      BagelClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
   }

   private void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1687 != null && BagelClient.MC.field_1724 != null) {
         int color = ColorUtil.withAlpha(Category.RENDER.getAccentColor(), 0.55);
         boolean wantPlayers = this.target.getSelected().equals("Players") || this.target.getSelected().equals("Both");
         boolean wantMobs = this.target.getSelected().equals("Mobs") || this.target.getSelected().equals("Both");
         double maxDistSq = this.range.getValue() * this.range.getValue();
         boolean through = this.throughWalls.isChecked();
         boolean includeSelf = this.showSelf.isChecked();
         ClientPlayerEntity self = BagelClient.MC.field_1724;
         ArrayList<Entity> targets = new ArrayList<>();
         double px = self.method_23317();
         double py = self.method_23318();
         double pz = self.method_23321();

         for (Entity entity : BagelClient.MC.field_1687.method_18112()) {
            double dz;
            double dy;
            double dx;
            if (entity != null
               && entity.method_5805()
               && (entity != self || includeSelf)
               && !((dx = entity.method_23317() - px) * dx + (dy = entity.method_23318() - py) * dy + (dz = entity.method_23321() - pz) * dz > maxDistSq)) {
               if (entity instanceof PlayerEntity && wantPlayers) {
                  targets.add(entity);
               } else if (entity instanceof LivingEntity && !(entity instanceof PlayerEntity) && wantMobs) {
                  targets.add(entity);
               }
            }
         }

         Camera camera = BagelClient.MC.field_1773.method_19418();
         RenderUtils.renderChams(event.matrices, camera, targets, color, through);
      }
   }
}
