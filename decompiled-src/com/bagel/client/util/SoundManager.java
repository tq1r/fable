package com.bagel.client.util;

import com.bagel.client.BagelClient;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class SoundManager {
   public static final SoundEvent NOTIFY = SoundEvent.method_47908(Identifier.method_60655("bagel-client", "ui.notify"));
   public static final SoundEvent TOGGLE_ON = SoundEvent.method_47908(Identifier.method_60655("bagel-client", "ui.toggle_on"));
   public static final SoundEvent TOGGLE_OFF = SoundEvent.method_47908(Identifier.method_60655("bagel-client", "ui.toggle_off"));
   public static final SoundEvent CLICK = SoundEvent.method_47908(Identifier.method_60655("bagel-client", "ui.click"));
   private boolean enabled = true;
   private float volume = 0.6F;
   private boolean toggleSoundsEnabled = true;
   private boolean clickSoundsEnabled = true;
   private boolean toastChimesEnabled = true;
   private final Map<String, Long> lastPlayedMs = new HashMap<>();
   private static final long RATE_LIMIT_MS = 80L;
   private static final SoundManager INSTANCE = new SoundManager();

   private SoundManager() {
   }

   public static SoundManager get() {
      return INSTANCE;
   }

   public void setEnabled(boolean v) {
      this.enabled = v;
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public void setVolume(float v) {
      this.volume = Math.max(0.0F, Math.min(1.0F, v));
   }

   public float getVolume() {
      return this.volume;
   }

   public void setToggleSoundsEnabled(boolean v) {
      this.toggleSoundsEnabled = v;
   }

   public void setClickSoundsEnabled(boolean v) {
      this.clickSoundsEnabled = v;
   }

   public void setToastChimesEnabled(boolean v) {
      this.toastChimesEnabled = v;
   }

   public void playNotify() {
      if (this.toastChimesEnabled) {
         this.play(NOTIFY, this.volume, 1.0F, "notify");
      }
   }

   public void playNotify(float pitch) {
      if (this.toastChimesEnabled) {
         this.play(NOTIFY, this.volume, pitch, "notify");
      }
   }

   public void toggleOn() {
      if (this.toggleSoundsEnabled) {
         this.play(TOGGLE_ON, this.volume, 1.0F, "toggle_on");
      }
   }

   public void toggleOff() {
      if (this.toggleSoundsEnabled) {
         this.play(TOGGLE_OFF, this.volume, 1.0F, "toggle_off");
      }
   }

   public void click() {
      if (this.clickSoundsEnabled) {
         this.play(CLICK, this.volume * 0.7F, 1.0F, "click");
      }
   }

   private void play(SoundEvent event, float vol, float pitch, String key) {
      if (this.enabled && !(vol <= 0.0F)) {
         long now = System.currentTimeMillis();
         Long last = this.lastPlayedMs.get(key);
         if (last == null || now - last >= 80L) {
            this.lastPlayedMs.put(key, now);
            if (this.lastPlayedMs.size() > 16) {
               this.lastPlayedMs.values().removeIf(ts -> now - ts > 80L);
            }

            try {
               if (BagelClient.MC.field_1724 == null) {
                  return;
               }

               BagelClient.MC.field_1724.method_5783(event, vol, pitch);
            } catch (Throwable var9) {
            }
         }
      }
   }
}
