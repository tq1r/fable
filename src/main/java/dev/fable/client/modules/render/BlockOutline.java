package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.event.WorldRenderListener;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.SliderSetting;
import dev.fable.client.util.ColorUtil;
import dev.fable.client.util.RenderUtils;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;

public final class BlockOutline extends Module {
   private final SliderSetting thickness = new SliderSetting("Thickness", "Outline thickness.", 2.0, 1.0, 5.0, 0.5, " px");

   public BlockOutline() {
      super("Block Outline", "Outlines the block you're looking at with accent color.", Category.VISUAL);
      this.addSetting(this.thickness);
      FableClient.EVENTS.add(WorldRenderListener.class, this::onWorldRender);
   }

   private void onWorldRender(WorldRenderListener.WorldRenderEvent event) {
      if (this.isEnabled() && FableClient.MC.player != null && FableClient.MC.world != null) {
         HitResult hit = FableClient.MC.crosshairTarget;
         if (hit != null && hit.getType() == Type.BLOCK) {
            BlockPos pos = ((BlockHitResult)hit).getBlockPos();
            if (pos != null) {
               int color = ColorUtil.withAlpha(Category.RENDER.getAccentColor(), 0.7);
               RenderUtils.renderBlockOutline(event.matrices, FableClient.MC.gameRenderer.getCamera(), pos, color);
            }
         }
      }
   }
}
