package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.WorldRenderListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.SliderSetting;
import com.bagel.client.util.ColorUtil;
import com.bagel.client.util.RenderUtils;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;

public final class BlockOutline extends Module {
   private final SliderSetting thickness = new SliderSetting("Thickness", "Outline thickness.", 2.0, 1.0, 5.0, 0.5, " px");

   public BlockOutline() {
      super("Block Outline", "Outlines the block you're looking at with accent color.", Category.VISUAL);
      this.addSetting(this.thickness);
      BagelClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
   }

   private void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null && BagelClient.MC.field_1687 != null) {
         HitResult hit = BagelClient.MC.field_1765;
         if (hit != null && hit.method_17783() == Type.field_1332) {
            BlockPos pos = ((BlockHitResult)hit).method_17777();
            if (pos != null) {
               int color = ColorUtil.withAlpha(Category.RENDER.getAccentColor(), 0.7);
               RenderUtils.renderBlockOutline(event.matrices, BagelClient.MC.field_1773.method_19418(), pos, color);
            }
         }
      }
   }
}
