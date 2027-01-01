package com.bagel.client.render.nanovg;

import com.bagel.client.BagelClient;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class NVGRenderer {
   public static final String FONT_MONOCRAFT = "monocraft";
   private static NVGRenderer instance;
   private long ctx;
   private boolean fontLoaded;
   private final List<ByteBuffer> retainedFontData = new ArrayList<>();
   private final ArrayDeque<Float> alphaStack = new ArrayDeque<>();
   private float appliedAlpha = 1.0F;

   private NVGRenderer() {
      this.ctx = NanoVGGL3.nvgCreate(1);
      if (this.ctx == 0L) {
         throw new IllegalStateException("Failed to create NanoVG context");
      }

      this.fontLoaded = this.loadFont("monocraft", "assets/bagel-client/fonts/monocraft.ttf");
      if (!this.fontLoaded) {
         BagelClient.LOGGER.warn("[NanoVG] monocraft.ttf failed to load — text rendering disabled");
      }
   }

   public static NVGRenderer get() {
      if (instance == null) {
         instance = new NVGRenderer();
      }

      return instance;
   }

   public static boolean isAvailable() {
      try {
         get();
         return true;
      } catch (Throwable t) {
         return false;
      }
   }

   public long ctx() {
      return this.ctx;
   }

   public boolean hasFont() {
      return this.fontLoaded;
   }

   private boolean loadFont(String name, String resourcePath) {
      try (InputStream in = NVGRenderer.class.getClassLoader().getResourceAsStream(resourcePath)) {
         if (in == null) {
            BagelClient.LOGGER.warn("[NanoVG] Font resource missing: {}", resourcePath);
            return false;
         } else {
            byte[] bytes = in.readAllBytes();
            ByteBuffer buffer = MemoryUtil.memAlloc(bytes.length);
            buffer.put(bytes).flip();
            int handle = NanoVG.nvgCreateFontMem(this.ctx, name, buffer, false);
            if (handle == -1) {
               MemoryUtil.memFree(buffer);
               BagelClient.LOGGER.warn("[NanoVG] Rejected font {}", resourcePath);
               return false;
            } else {
               this.retainedFontData.add(buffer);
               return true;
            }
         }
      } catch (IOException e) {
         BagelClient.LOGGER.error("[NanoVG] Failed to load font {}", resourcePath, e);
         return false;
      }
   }

   public void beginFrame(float width, float height, float pixelRatio) {
      this.alphaStack.clear();
      this.appliedAlpha = 1.0F;
      NanoVG.nvgBeginFrame(this.ctx, width, height, pixelRatio);
   }

   public void endFrame() {
      NanoVG.nvgEndFrame(this.ctx);
   }

   public void save() {
      this.alphaStack.push(this.appliedAlpha);
      NanoVG.nvgSave(this.ctx);
   }

   public void restore() {
      if (!this.alphaStack.isEmpty()) {
         this.appliedAlpha = this.alphaStack.pop();
      }

      NanoVG.nvgRestore(this.ctx);
   }

   public void scale(float s) {
      NanoVG.nvgScale(this.ctx, s, s);
   }

   public void translate(float x, float y) {
      NanoVG.nvgTranslate(this.ctx, x, y);
   }

   public void alpha(float a) {
      this.appliedAlpha = this.appliedAlpha * Math.clamp(a, 0.0F, 1.0F);
      NanoVG.nvgGlobalAlpha(this.ctx, this.appliedAlpha);
   }

   public void scissor(float x, float y, float w, float h) {
      NanoVG.nvgIntersectScissor(this.ctx, x, y, w, h);
   }

   public void rect(float x, float y, float w, float h, float radius, int argb) {
      MemoryStack stack = MemoryStack.stackPush();

      try {
         NanoVG.nvgBeginPath(this.ctx);
         NanoVG.nvgRoundedRect(this.ctx, x, y, w, h, radius);
         NanoVG.nvgFillColor(this.ctx, color(stack, argb));
         NanoVG.nvgFill(this.ctx);
      } catch (Throwable var11) {
         if (stack != null) {
            try {
               stack.close();
            } catch (Throwable var10) {
               var11.addSuppressed(var10);
            }
         }

         throw var11;
      }

      if (stack != null) {
         stack.close();
      }
   }

   public void rectVarying(float x, float y, float w, float h, float rtl, float rtr, float rbr, float rbl, int argb) {
      MemoryStack stack = MemoryStack.stackPush();

      try {
         NanoVG.nvgBeginPath(this.ctx);
         NanoVG.nvgRoundedRectVarying(this.ctx, x, y, w, h, rtl, rtr, rbr, rbl);
         NanoVG.nvgFillColor(this.ctx, color(stack, argb));
         NanoVG.nvgFill(this.ctx);
      } catch (Throwable var14) {
         if (stack != null) {
            try {
               stack.close();
            } catch (Throwable var13) {
               var14.addSuppressed(var13);
            }
         }

         throw var14;
      }

      if (stack != null) {
         stack.close();
      }
   }

   public void rectGradient(float x, float y, float w, float h, float radius, int from, int to, boolean vertical) {
      MemoryStack stack = MemoryStack.stackPush();

      try {
         NVGPaint paint = NVGPaint.malloc(stack);
         float ex = vertical ? x : x + w;
         float ey = vertical ? y + h : y;
         NanoVG.nvgLinearGradient(this.ctx, x, y, ex, ey, color(stack, from), color(stack, to), paint);
         NanoVG.nvgBeginPath(this.ctx);
         NanoVG.nvgRoundedRect(this.ctx, x, y, w, h, radius);
         NanoVG.nvgFillPaint(this.ctx, paint);
         NanoVG.nvgFill(this.ctx);
      } catch (Throwable var14) {
         if (stack != null) {
            try {
               stack.close();
            } catch (Throwable var13) {
               var14.addSuppressed(var13);
            }
         }

         throw var14;
      }

      if (stack != null) {
         stack.close();
      }
   }

   public void rectOutline(float x, float y, float w, float h, float radius, float stroke, int argb) {
      MemoryStack stack = MemoryStack.stackPush();

      try {
         NanoVG.nvgBeginPath(this.ctx);
         NanoVG.nvgRoundedRect(this.ctx, x + stroke / 2.0F, y + stroke / 2.0F, w - stroke, h - stroke, radius);
         NanoVG.nvgStrokeColor(this.ctx, color(stack, argb));
         NanoVG.nvgStrokeWidth(this.ctx, stroke);
         NanoVG.nvgStroke(this.ctx);
      } catch (Throwable var12) {
         if (stack != null) {
            try {
               stack.close();
            } catch (Throwable var11) {
               var12.addSuppressed(var11);
            }
         }

         throw var12;
      }

      if (stack != null) {
         stack.close();
      }
   }

   public void glow(float x, float y, float w, float h, float radius, float spread, int argb) {
      MemoryStack stack = MemoryStack.stackPush();

      try {
         NVGPaint paint = NVGPaint.malloc(stack);
         NanoVG.nvgBoxGradient(this.ctx, x, y, w, h, radius, spread * 2.0F, color(stack, argb), color(stack, withAlpha(argb, 0)), paint);
         NanoVG.nvgBeginPath(this.ctx);
         NanoVG.nvgRoundedRect(this.ctx, x - spread, y - spread, w + spread * 2.0F, h + spread * 2.0F, radius + spread);
         NanoVG.nvgFillPaint(this.ctx, paint);
         NanoVG.nvgFill(this.ctx);
      } catch (Throwable var12) {
         if (stack != null) {
            try {
               stack.close();
            } catch (Throwable var11) {
               var12.addSuppressed(var11);
            }
         }

         throw var12;
      }

      if (stack != null) {
         stack.close();
      }
   }

   public void circle(float cx, float cy, float r, int argb) {
      MemoryStack stack = MemoryStack.stackPush();

      try {
         NanoVG.nvgBeginPath(this.ctx);
         NanoVG.nvgCircle(this.ctx, cx, cy, r);
         NanoVG.nvgFillColor(this.ctx, color(stack, argb));
         NanoVG.nvgFill(this.ctx);
      } catch (Throwable var9) {
         if (stack != null) {
            try {
               stack.close();
            } catch (Throwable var8) {
               var9.addSuppressed(var8);
            }
         }

         throw var9;
      }

      if (stack != null) {
         stack.close();
      }
   }

   public void line(float x1, float y1, float x2, float y2, float width, int argb) {
      MemoryStack stack = MemoryStack.stackPush();

      try {
         NanoVG.nvgBeginPath(this.ctx);
         NanoVG.nvgMoveTo(this.ctx, x1, y1);
         NanoVG.nvgLineTo(this.ctx, x2, y2);
         NanoVG.nvgStrokeColor(this.ctx, color(stack, argb));
         NanoVG.nvgStrokeWidth(this.ctx, width);
         NanoVG.nvgLineCap(this.ctx, 1);
         NanoVG.nvgStroke(this.ctx);
      } catch (Throwable var11) {
         if (stack != null) {
            try {
               stack.close();
            } catch (Throwable var10) {
               var11.addSuppressed(var10);
            }
         }

         throw var11;
      }

      if (stack != null) {
         stack.close();
      }
   }

   public float text(String str, float x, float y, float size, int argb) {
      if (!this.fontLoaded) {
         return 0.0F;
      }

      MemoryStack stack = MemoryStack.stackPush();

      float var8;
      try {
         NanoVG.nvgFontFace(this.ctx, "monocraft");
         NanoVG.nvgFontSize(this.ctx, size);
         NanoVG.nvgTextAlign(this.ctx, 17);
         NanoVG.nvgFillColor(this.ctx, color(stack, argb));
         float f = NanoVG.nvgText(this.ctx, x, y, str) - x;
         var8 = f;
      } catch (Throwable var10) {
         if (stack != null) {
            try {
               stack.close();
            } catch (Throwable var9) {
               var10.addSuppressed(var9);
            }
         }

         throw var10;
      }

      if (stack != null) {
         stack.close();
      }

      return var8;
   }

   public float textWidth(String str, float size) {
      if (!this.fontLoaded) {
         return 0.0F;
      }

      NanoVG.nvgFontFace(this.ctx, "monocraft");
      NanoVG.nvgFontSize(this.ctx, size);
      NanoVG.nvgTextAlign(this.ctx, 17);
      return NanoVG.nvgTextBounds(this.ctx, 0.0F, 0.0F, str, (FloatBuffer)null);
   }

   public void image(int image, float x, float y, float w, float h, int tint) {
      if (image > 0) {
         MemoryStack stack = MemoryStack.stackPush();

         try {
            NVGPaint paint = NVGPaint.malloc(stack);
            NanoVG.nvgImagePattern(this.ctx, x, y, w, h, 0.0F, image, 1.0F, paint);
            paint.innerColor(color(stack, tint));
            NanoVG.nvgBeginPath(this.ctx);
            NanoVG.nvgRect(this.ctx, x, y, w, h);
            NanoVG.nvgFillPaint(this.ctx, paint);
            NanoVG.nvgFill(this.ctx);
         } catch (Throwable var11) {
            if (stack != null) {
               try {
                  stack.close();
               } catch (Throwable var10) {
                  var11.addSuppressed(var10);
               }
            }

            throw var11;
         }

         if (stack != null) {
            stack.close();
         }
      }
   }

   public static int withAlpha(int argb, int alpha) {
      int a = Math.max(0, Math.min(255, alpha));
      return a << 24 | argb & 16777215;
   }

   public static int withAlphaF(int argb, float alpha) {
      return withAlpha(argb, (int)(alpha * 255.0F));
   }

   private static NVGColor color(MemoryStack stack, int argb) {
      return NanoVG.nvgRGBA((byte)(argb >> 16 & 0xFF), (byte)(argb >> 8 & 0xFF), (byte)(argb & 0xFF), (byte)(argb >> 24 & 0xFF), NVGColor.malloc(stack));
   }
}
