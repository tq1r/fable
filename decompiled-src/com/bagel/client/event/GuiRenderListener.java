package com.bagel.client.event;

import net.minecraft.class_332;

public interface GuiRenderListener {
   void onGuiRender(GuiRenderListener.GuiRenderEvent var1);

   final class GuiRenderEvent {
      public final class_332 context;
      public final float tickDelta;

      public GuiRenderEvent(class_332 context, float tickDelta) {
         this.context = context;
         this.tickDelta = tickDelta;
      }

      public void fire(EventManager events) {
         for (GuiRenderListener listener : events.getListeners(GuiRenderListener.class)) {
            try {
               listener.onGuiRender(this);
            } catch (Exception var5) {
               EventManager.logListenerCrash("gui render", var5);
            }
         }
      }
   }
}
