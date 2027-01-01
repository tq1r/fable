package dev.fable.client.event;

import net.minecraft.client.util.math.MatrixStack;

public interface WorldRenderListener {
   void onWorldRender(WorldRenderListener.WorldRenderEvent var1);

   final class WorldRenderEvent {
      public final MatrixStack matrices;
      public final float partialTicks;

      public WorldRenderEvent(MatrixStack matrices, float partialTicks) {
         this.matrices = matrices;
         this.partialTicks = partialTicks;
      }

      public void fire(EventManager events) {
         for (WorldRenderListener listener : events.getListeners(WorldRenderListener.class)) {
            try {
               listener.onWorldRender(this);
            } catch (Exception var5) {
               EventManager.logListenerCrash("world render", var5);
            }
         }
      }
   }
}
