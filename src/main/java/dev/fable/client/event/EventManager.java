package dev.fable.client.event;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class EventManager {
   private final Map<Class<?>, List<Object>> listeners = new ConcurrentHashMap<>();
   private static final Logger LOGGER = LoggerFactory.getLogger("fable-client");
   private static volatile long lastCrashLog;

   public <T> void add(Class<T> type, T listener) {
      this.listeners.computeIfAbsent(type, k -> Collections.synchronizedList(new ArrayList<>())).add(listener);
   }

   public <T> void remove(Class<T> type, T listener) {
      List<Object> list = this.listeners.get(type);
      if (list != null) {
         list.remove(listener);
      }
   }

   public <T> List<T> getListeners(Class<T> type) {
      List<Object> list = this.listeners.get(type);
      if (list == null) {
         return List.of();
      }

      synchronized (list) {
         @SuppressWarnings("unchecked")
         List<T> copy = (List<T>)(List<?>)new ArrayList<>(list);
         return copy;
      }
   }

   static void logListenerCrash(String hook, Throwable t) {
      long now = System.currentTimeMillis();
      if (now - lastCrashLog >= 10000L) {
         lastCrashLog = now;
         LOGGER.error("Fable: {} listener threw an exception - skipping it to keep the game running", hook, t);
      }
   }
}
