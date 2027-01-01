package dev.fable.client.event;

public interface UpdateListener {
   void onUpdate(UpdateListener.UpdateEvent var1);

   final class UpdateEvent {
      public static final UpdateListener.UpdateEvent INSTANCE = new UpdateListener.UpdateEvent();

      private UpdateEvent() {
      }

      public void fire(EventManager events) {
         for (UpdateListener listener : events.getListeners(UpdateListener.class)) {
            try {
               listener.onUpdate(this);
            } catch (Exception var5) {
               EventManager.logListenerCrash("client tick", var5);
            }
         }
      }
   }
}
