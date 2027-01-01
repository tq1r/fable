package dev.fable.client.event;

public interface KeyEventListener {
   void onKeyPress(KeyEventListener.KeyPressEvent var1);

   final class KeyPressEvent {
      public final int key;
      public final int scancode;
      public final int action;
      public final int modifiers;
      private boolean cancelled;

      public KeyPressEvent(int key, int scancode, int action, int modifiers) {
         this.key = key;
         this.scancode = scancode;
         this.action = action;
         this.modifiers = modifiers;
      }

      public void setCancelled() {
         this.cancelled = true;
      }

      public boolean isCancelled() {
         return this.cancelled;
      }

      public void fire(EventManager events) {
         for (KeyEventListener listener : events.getListeners(KeyEventListener.class)) {
            try {
               listener.onKeyPress(this);
            } catch (Exception var5) {
               EventManager.logListenerCrash("key input", var5);
            }
         }
      }
   }
}
