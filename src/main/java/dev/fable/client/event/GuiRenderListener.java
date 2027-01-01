package dev.fable.client.event;

import net.minecraft.client.gui.DrawContext;

public interface GuiRenderListener {
   void onGuiRender(GuiRenderListener.GuiRenderEvent var1);

   final class GuiRenderEvent {
      public final DrawContext context;
      public final float tickDelta;

      public GuiRenderEvent(DrawContext context, float tickDelta) {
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
