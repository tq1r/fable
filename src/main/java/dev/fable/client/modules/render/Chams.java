package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.event.WorldRenderListener;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CheckboxSetting;
import dev.fable.client.module.settings.CycleSetting;
import dev.fable.client.module.settings.SliderSetting;
import dev.fable.client.util.ColorUtil;
import dev.fable.client.util.RenderUtils;
import java.util.ArrayList;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.network.ClientPlayerEntity;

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
      FableClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
   }

   private void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && FableClient.MC.world != null && FableClient.MC.player != null) {
         int color = ColorUtil.withAlpha(Category.RENDER.getAccentColor(), 0.55);
         boolean wantPlayers = this.target.getSelected().equals("Players") || this.target.getSelected().equals("Both");
         boolean wantMobs = this.target.getSelected().equals("Mobs") || this.target.getSelected().equals("Both");
         double maxDistSq = this.range.getValue() * this.range.getValue();
         boolean through = this.throughWalls.isChecked();
         boolean includeSelf = this.showSelf.isChecked();
         ClientPlayerEntity self = FableClient.MC.player;
         ArrayList<Entity> targets = new ArrayList<>();
         double px = self.getX();
         double py = self.getY();
         double pz = self.getZ();

         for (Entity entity : FableClient.MC.world.getEntities()) {
            double dz;
            double dy;
            double dx;
            if (entity != null
               && entity.isAlive()
               && (entity != self || includeSelf)
               && !((dx = entity.getX() - px) * dx + (dy = entity.getY() - py) * dy + (dz = entity.getZ() - pz) * dz > maxDistSq)) {
               if (entity instanceof PlayerEntity && wantPlayers) {
                  targets.add(entity);
               } else if (entity instanceof LivingEntity && !(entity instanceof PlayerEntity) && wantMobs) {
                  targets.add(entity);
               }
            }
         }

         Camera camera = FableClient.MC.gameRenderer.getCamera();
         RenderUtils.renderChams(event.matrices, camera, targets, color, through);
      }
   }
}
