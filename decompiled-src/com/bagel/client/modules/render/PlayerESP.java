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
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;

public final class PlayerESP extends Module {
   private final CycleSetting style = new CycleSetting("Style", "Boxes, tracers, or both.", new String[]{"Boxes", "Tracers", "Both"}, 2);
   private final CycleSetting colorMode = new CycleSetting(
      "Colors", "Distance colors, health colors, or friend/enemy.", new String[]{"Distance", "Health", "Friends"}, 0
   );
   private final CycleSetting tracerColor = new CycleSetting(
      "Tracer Color",
      "Color of tracer lines (used in Static mode).",
      new String[]{"Default", "White", "Red", "Orange", "Yellow", "Green", "Aqua", "Blue", "Purple", "Pink", "Rainbow"},
      0
   );
   private final SliderSetting distance = new SliderSetting("Distance", "How far away players are highlighted.", 256.0, 32.0, 512.0, 16.0, " blocks");
   private final CheckboxSetting skipFriends = new CheckboxSetting(
      "Skip Friends", "Don't render ESP on friends (1.21: no-op, no FriendManager on this version).", false
   );
   private final ColorAnimSettings anim = new ColorAnimSettings("ESP");
   private final ColorModeContext animContext = new ColorModeContext();

   public PlayerESP() {
      super("Player ESP", "Shows where other players are, even through walls.", Category.ESP);
      this.addSetting(this.style);
      this.addSetting(this.colorMode);
      this.addSetting(this.tracerColor);
      this.addSetting(this.distance);
      this.addSetting(this.skipFriends);
      this.anim.addSettingsTo(this);
      BagelClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
   }

   private void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null && BagelClient.MC.field_1687 != null) {
         ArrayList<PlayerEntity> players = new ArrayList<>();
         double maxDistSq = this.distance.getValue() * this.distance.getValue();
         double px = BagelClient.MC.field_1724.method_23317();
         double py = BagelClient.MC.field_1724.method_23318();
         double pz = BagelClient.MC.field_1724.method_23321();

         for (AbstractClientPlayerEntity player : BagelClient.MC.field_1687.method_18456()) {
            double dz;
            double dy;
            double dx;
            if (player != BagelClient.MC.field_1724
               && player.method_5805()
               && !((dx = player.method_23317() - px) * dx + (dy = player.method_23318() - py) * dy + (dz = player.method_23321() - pz) * dz > maxDistSq)) {
               players.add(player);
            }
         }

         if (!players.isEmpty()) {
            float partialTicks = event.partialTicks;
            long renderTimeMs = System.currentTimeMillis();
            int themeAccent = ThemeManager.getAccent();
            ColorModeContext ctx = this.anim.buildContext(this.animContext, renderTimeMs, themeAccent);
            if (this.style.isSelected("Boxes") || this.style.isSelected("Both")) {
               if (this.anim.getMode() == ColorMode.STATIC) {
                  RenderUtils.drawEspBoxes(event.matrices, players, partialTicks, this.colorMode.isSelected("Health"));
               } else {
                  RenderUtils.drawEspBoxesAnimated(event.matrices, players, partialTicks, ctx, this.anim.getMode());
               }
            }

            if (this.style.isSelected("Tracers") || this.style.isSelected("Both")) {
               if (this.anim.getMode() == ColorMode.STATIC) {
                  RenderUtils.drawEspTracers(event.matrices, players, partialTicks, this.colorMode.isSelected("Health"));
               } else {
                  RenderUtils.drawEspTracersAnimated(event.matrices, players, partialTicks, this, ctx, this.anim.getMode());
               }
            }
         }
      }
   }

   public int getColor(PlayerEntity player, boolean healthMode) {
      if (healthMode) {
         float health = player.method_6032() + player.method_6067();
         float maxHealth = 20.0F;
         float fraction = Math.max(0.0F, Math.min(1.0F, health / maxHealth));
         return this.fadeColor(1.0F - fraction, fraction, 0.0F, 0.65F);
      } else {
         float distance = BagelClient.MC.field_1724.method_5739(player);
         float f = Math.min(1.0F, distance / 32.0F);
         return this.fadeColor(f, 1.0F - f, 0.25F, 0.65F);
      }
   }

   private int fadeColor(float r, float g, float b, float alpha) {
      int ri = (int)(r * 255.0F);
      int gi = (int)(g * 255.0F);
      int bi = (int)(b * 255.0F);
      int ai = (int)(alpha * 255.0F);
      return ai << 24 | ri << 16 | gi << 8 | bi;
   }

   public CycleSetting getTracerColor() {
      return this.tracerColor;
   }
}
