package com.bagel.client.event;

import net.minecraft.class_4587;

public interface WorldRenderListener {
   void onWorldRender(WorldRenderListener.WorldRenderEvent var1);

   final class WorldRenderEvent {
      public final class_4587 matrices;
      public final float partialTicks;

      public WorldRenderEvent(class_4587 matrices, float partialTicks) {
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
