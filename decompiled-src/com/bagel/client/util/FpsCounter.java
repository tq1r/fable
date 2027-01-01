package com.bagel.client.util;

import com.bagel.client.BagelClient;
import java.util.ArrayDeque;
import java.util.Queue;

public final class FpsCounter {
   private final Queue<Integer> history = new ArrayDeque<>();
   private int frames;
   private int fps;

   public void tick() {
      this.frames++;
      if (BagelClient.MC.field_1724 != null && this.frames % 20 == 0) {
         this.history.add(BagelClient.MC.method_47599());
         if (this.history.size() > 3) {
            this.history.remove();
         }

         this.fps = (int)this.history.stream().mapToInt(Integer::intValue).average().orElse(0.0);
      }
   }

   public int get() {
      return this.fps <= 0 ? BagelClient.MC.method_47599() : this.fps;
   }
}
