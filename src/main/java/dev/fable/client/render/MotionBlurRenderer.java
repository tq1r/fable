package dev.fable.client.render;

import dev.fable.client.FableClient;
import dev.fable.client.modules.render.MotionBlur;
import java.nio.ByteBuffer;
import org.lwjgl.opengl.GL11;

public final class MotionBlurRenderer {
   private static int historyTex = -1;
   private static int texW;
   private static int texH;
   private static boolean primed;
   private static long lastNanos;
   private static double enableAmount;

   private MotionBlurRenderer() {
   }

   public static void render() {
      MotionBlur module = (MotionBlur)FableClient.MODULES.getByName("Motion Blur");
      if (module != null && module.isEnabled()) {
         if (FableClient.MC.currentScreen == null) {
            int width = FableClient.MC.getWindow().getFramebufferWidth();
            int height = FableClient.MC.getWindow().getFramebufferHeight();
            if (width > 0 && height > 0) {
               long now = System.nanoTime();
               double dt = lastNanos == 0L ? 0.0 : (now - lastNanos) / 1.0E9;
               lastNanos = now;
               double easeT = 1.0 - Math.exp(-12.0 * Math.max(0.0, dt));
               if ((enableAmount = enableAmount + (1.0 - enableAmount) * easeT) > 0.999) {
                  enableAmount = 1.0;
               }

               if (historyTex == -1 || texW != width || texH != height) {
                  allocate(width, height);
                  primed = false;
               }

               double base = module.retention();
               if (module.fpsCompensated() && dt > 0.0) {
                  base = Math.pow(base, dt * 60.0);
               }

               double retention = Math.min(base * enableAmount, 0.97);
               if (!primed) {
                  copyToHistory(width, height);
                  primed = true;
               } else {
                  GL11.glEnable(3553);
                  GL11.glEnable(3042);
                  GL11.glBlendFunc(770, 771);
                  GL11.glDisable(2929);
                  GL11.glDisable(2896);
                  GL11.glBindTexture(3553, historyTex);
                  GL11.glTexParameteri(3553, 10241, 9729);
                  GL11.glTexParameteri(3553, 10240, 9729);
                  float alpha = (float)retention;
                  if (module.accentTint.isChecked() && module.tintAmountValue() > 0.0F) {
                     int accent = module.accentColor();
                     float tintR = (accent >> 16 & 0xFF) / 255.0F;
                     float tintG = (accent >> 8 & 0xFF) / 255.0F;
                     float tintB = (accent & 0xFF) / 255.0F;
                     float tintA = module.tintAmountValue();
                     GL11.glColor4f(1.0F - tintA + tintR * tintA, 1.0F - tintA + tintG * tintA, 1.0F - tintA + tintB * tintA, alpha);
                  } else {
                     GL11.glColor4f(1.0F, 1.0F, 1.0F, alpha);
                  }

                  GL11.glBegin(7);
                  GL11.glTexCoord2f(0.0F, 0.0F);
                  GL11.glVertex2f(-1.0F, -1.0F);
                  GL11.glTexCoord2f(1.0F, 0.0F);
                  GL11.glVertex2f(1.0F, -1.0F);
                  GL11.glTexCoord2f(1.0F, 1.0F);
                  GL11.glVertex2f(1.0F, 1.0F);
                  GL11.glTexCoord2f(0.0F, 1.0F);
                  GL11.glVertex2f(-1.0F, 1.0F);
                  GL11.glEnd();
                  GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                  GL11.glDisable(3553);
                  GL11.glEnable(2929);
                  copyToHistory(width, height);
               }
            }
         }
      }
   }

   private static void allocate(int width, int height) {
      if (historyTex != -1) {
         GL11.glDeleteTextures(historyTex);
      }

      historyTex = GL11.glGenTextures();
      GL11.glBindTexture(3553, historyTex);
      GL11.glTexImage2D(3553, 0, 6408, width, height, 0, 6408, 5121, (ByteBuffer)null);
      GL11.glTexParameteri(3553, 10241, 9729);
      GL11.glTexParameteri(3553, 10240, 9729);
      texW = width;
      texH = height;
   }

   private static void copyToHistory(int width, int height) {
      GL11.glBindTexture(3553, historyTex);
      GL11.glCopyTexSubImage2D(3553, 0, 0, 0, 0, 0, width, height);
   }

   public static void reset() {
      primed = false;
      enableAmount = 0.0;
      lastNanos = 0L;
   }
}
