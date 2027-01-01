package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.event.WorldRenderListener;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CheckboxSetting;
import dev.fable.client.module.settings.CycleSetting;
import dev.fable.client.module.settings.SliderSetting;
import dev.fable.client.theme.ColorAnimSettings;
import dev.fable.client.theme.ColorMode;
import dev.fable.client.theme.ColorModeContext;
import dev.fable.client.theme.ThemeManager;
import dev.fable.client.util.RenderUtils;
import java.util.ArrayList;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;

public final class MobESP extends Module {
   private final CycleSetting style = new CycleSetting("Style", "Boxes, tracers, or both.", new String[]{"Boxes", "Tracers", "Both"}, 0);
   private final CheckboxSetting hostiles = new CheckboxSetting("Hostiles", "Red boxes on hostile mobs.", true);
   private final CheckboxSetting passives = new CheckboxSetting("Passives", "Green boxes on animals.", true);
   private final CheckboxSetting villagers = new CheckboxSetting("Villagers", "Aqua boxes on villagers.", true);
   private final SliderSetting distance = new SliderSetting("Distance", "How far away mobs are highlighted.", 64.0, 16.0, 256.0, 8.0, " blocks");
   private final CycleSetting tracerColor = new CycleSetting(
      "Tracer Color",
      "Legacy color of the tracer lines (only used when ESP Color Mode = Static).",
      new String[]{"Default", "White", "Red", "Orange", "Yellow", "Green", "Aqua", "Blue", "Purple", "Pink", "Rainbow"},
      0
   );
   private final ColorAnimSettings anim = new ColorAnimSettings("ESP");
   private final ColorModeContext animContext = new ColorModeContext();

   public MobESP() {
      super("Mob ESP", "Outlines mobs through walls, color-coded by type.", Category.ESP);
      this.addSetting(this.style);
      this.addSetting(this.hostiles);
      this.addSetting(this.passives);
      this.addSetting(this.villagers);
      this.addSetting(this.distance);
      this.addSetting(this.tracerColor);
      this.anim.addSettingsTo(this);
      FableClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
   }

   private void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && FableClient.MC.player != null && FableClient.MC.world != null) {
         boolean wantHostiles = this.hostiles.isChecked();
         boolean wantPassives = this.passives.isChecked();
         boolean wantVillagers = this.villagers.isChecked();
         if (wantHostiles || wantPassives || wantVillagers) {
            ArrayList<LivingEntity> mobs = new ArrayList<>();
            double maxDistSq = this.distance.getValue() * this.distance.getValue();
            double px = FableClient.MC.player.getX();
            double py = FableClient.MC.player.getY();
            double pz = FableClient.MC.player.getZ();

            for (Entity entity : FableClient.MC.world.getEntities()) {
               double dz;
               double dy;
               double dx;
               LivingEntity living;
               if (entity instanceof LivingEntity
                  && (living = (LivingEntity)entity).isAlive()
                  && !(living instanceof PlayerEntity)
                  && (
                     wantHostiles && living instanceof Monster
                        || wantVillagers && living instanceof VillagerEntity
                        || wantPassives && living instanceof AnimalEntity
                  )
                  && !((dx = living.getX() - px) * dx + (dy = living.getY() - py) * dy + (dz = living.getZ() - pz) * dz > maxDistSq)) {
                  mobs.add(living);
               }
            }

            if (!mobs.isEmpty()) {
               float partialTicks = event.partialTicks;
               long renderTimeMs = System.currentTimeMillis();
               int themeAccent = ThemeManager.getAccent();
               ColorModeContext ctx = this.anim.buildContext(this.animContext, renderTimeMs, themeAccent);
               boolean animated = this.anim.getMode() != ColorMode.STATIC;
               if (this.style.isSelected("Boxes") || this.style.isSelected("Both")) {
                  if (animated) {
                     RenderUtils.drawMobBoxesAnimated(event.matrices, mobs, partialTicks, ctx, this.anim.getMode());
                  } else {
                     RenderUtils.drawMobBoxes(event.matrices, mobs, partialTicks);
                  }
               }

               if (this.style.isSelected("Tracers") || this.style.isSelected("Both")) {
                  if (animated) {
                     RenderUtils.drawMobTracersAnimated(event.matrices, mobs, partialTicks, ctx, this.anim.getMode());
                  } else {
                     RenderUtils.drawMobTracers(event.matrices, mobs, partialTicks);
                  }
               }
            }
         }
      }
   }

   public int getColor(LivingEntity mob) {
      int b;
      int g;
      int r;
      if (mob instanceof Monster) {
         r = 224;
         g = 76;
         b = 60;
      } else if (mob instanceof VillagerEntity) {
         r = 76;
         g = 200;
         b = 214;
      } else {
         r = 90;
         g = 204;
         b = 102;
      }

      float d = FableClient.MC.player.distanceTo(mob);
      float f = Math.min(1.0F, d / (float)this.distance.getValue());
      int a = (int)(204.0F - 119.0F * f);
      return a << 24 | r << 16 | g << 8 | b;
   }

   public CycleSetting getTracerColor() {
      return this.tracerColor;
   }
}
