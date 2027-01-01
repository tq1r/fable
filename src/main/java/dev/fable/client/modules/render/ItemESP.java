package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.event.WorldRenderListener;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CycleSetting;
import dev.fable.client.module.settings.SliderSetting;
import dev.fable.client.theme.ColorAnimSettings;
import dev.fable.client.theme.ColorMode;
import dev.fable.client.theme.ColorModeContext;
import dev.fable.client.theme.ThemeManager;
import dev.fable.client.util.RenderUtils;
import java.util.ArrayList;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;

public final class ItemESP extends Module {
   private final CycleSetting style = new CycleSetting("Style", "Boxes, tracers, or both.", new String[]{"Boxes", "Tracers", "Both"}, 0);
   private final SliderSetting distance = new SliderSetting("Distance", "How far away items are highlighted.", 48.0, 8.0, 128.0, 4.0, " blocks");
   private final CycleSetting tracerColor = new CycleSetting(
      "Tracer Color",
      "Legacy color of the tracer lines (only used when ESP Color Mode = Static).",
      new String[]{"Default", "White", "Red", "Orange", "Yellow", "Green", "Aqua", "Blue", "Purple", "Pink", "Rainbow"},
      0
   );
   private final ColorAnimSettings anim = new ColorAnimSettings("ESP");
   private final ColorModeContext animContext = new ColorModeContext();

   public ItemESP() {
      super("Item ESP", "Outlines dropped items through walls.", Category.ESP);
      this.addSetting(this.style);
      this.addSetting(this.distance);
      this.addSetting(this.tracerColor);
      this.anim.addSettingsTo(this);
      FableClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
   }

   private void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && FableClient.MC.player != null && FableClient.MC.world != null) {
         ArrayList<ItemEntity> items = new ArrayList<>();
         double maxDistSq = this.distance.getValue() * this.distance.getValue();
         double px = FableClient.MC.player.getX();
         double py = FableClient.MC.player.getY();
         double pz = FableClient.MC.player.getZ();

         for (Entity entity : FableClient.MC.world.getEntities()) {
            double dz;
            double dy;
            double dx;
            ItemEntity item;
            if (entity instanceof ItemEntity
               && (item = (ItemEntity)entity).isAlive()
               && !((dx = item.getX() - px) * dx + (dy = item.getY() - py) * dy + (dz = item.getZ() - pz) * dz > maxDistSq)) {
               items.add(item);
            }
         }

         if (!items.isEmpty()) {
            float partialTicks = event.partialTicks;
            long renderTimeMs = System.currentTimeMillis();
            int themeAccent = ThemeManager.getAccent();
            ColorModeContext ctx = this.anim.buildContext(this.animContext, renderTimeMs, themeAccent);
            boolean animated = this.anim.getMode() != ColorMode.STATIC;
            if (this.style.isSelected("Boxes") || this.style.isSelected("Both")) {
               if (animated) {
                  RenderUtils.drawItemBoxesAnimated(event.matrices, items, partialTicks, ctx, this.anim.getMode());
               } else {
                  RenderUtils.drawItemBoxes(event.matrices, items, partialTicks);
               }
            }

            if (this.style.isSelected("Tracers") || this.style.isSelected("Both")) {
               if (animated) {
                  RenderUtils.drawItemTracersAnimated(event.matrices, items, partialTicks, ctx, this.anim.getMode());
               } else {
                  RenderUtils.drawItemTracers(event.matrices, items, partialTicks);
               }
            }
         }
      }
   }

   public CycleSetting getTracerColor() {
      return this.tracerColor;
   }
}
