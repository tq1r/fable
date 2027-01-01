package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.WorldRenderListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.CycleSetting;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.theme.ColorAnimSettings;
import com.bagel.client.theme.ColorMode;
import com.bagel.client.theme.ColorModeContext;
import com.bagel.client.theme.ThemeManager;
import com.bagel.client.util.RenderUtils;
import java.util.ArrayList;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.AnimalEntity;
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
      BagelClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
   }

   private void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null && BagelClient.MC.field_1687 != null) {
         boolean wantHostiles = this.hostiles.isChecked();
         boolean wantPassives = this.passives.isChecked();
         boolean wantVillagers = this.villagers.isChecked();
         if (wantHostiles || wantPassives || wantVillagers) {
            ArrayList<LivingEntity> mobs = new ArrayList<>();
            double maxDistSq = this.distance.getValue() * this.distance.getValue();
            double px = BagelClient.MC.field_1724.method_23317();
            double py = BagelClient.MC.field_1724.method_23318();
            double pz = BagelClient.MC.field_1724.method_23321();

            for (Entity entity : BagelClient.MC.field_1687.method_18112()) {
               double dz;
               double dy;
               double dx;
               LivingEntity living;
               if (entity instanceof LivingEntity
                  && (living = (LivingEntity)entity).method_5805()
                  && !(living instanceof PlayerEntity)
                  && (
                     wantHostiles && living instanceof Monster
                        || wantVillagers && living instanceof VillagerEntity
                        || wantPassives && living instanceof AnimalEntity
                  )
                  && !((dx = living.method_23317() - px) * dx + (dy = living.method_23318() - py) * dy + (dz = living.method_23321() - pz) * dz > maxDistSq)) {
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

      float d = BagelClient.MC.field_1724.method_5739(mob);
      float f = Math.min(1.0F, d / (float)this.distance.getValue());
      int a = (int)(204.0F - 119.0F * f);
      return a << 24 | r << 16 | g << 8 | b;
   }

   public CycleSetting getTracerColor() {
      return this.tracerColor;
   }
}
