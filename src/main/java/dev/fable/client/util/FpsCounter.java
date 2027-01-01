package dev.fable.client.util;

import dev.fable.client.FableClient;
import java.util.ArrayDeque;
import java.util.Queue;

public final class FpsCounter {
   private final Queue<Integer> history = new ArrayDeque<>();
   private int frames;
   private int fps;

   public void tick() {
      this.frames++;
      if (FableClient.MC.player != null && this.frames % 20 == 0) {
         this.history.add(FableClient.MC.getCurrentFps());
         if (this.history.size() > 3) {
            this.history.remove();
         }

         this.fps = (int)this.history.stream().mapToInt(Integer::intValue).average().orElse(0.0);
      }
   }

   public int get() {
      return this.fps <= 0 ? FableClient.MC.getCurrentFps() : this.fps;
   }
}
