package com.bagel.client.util;

import com.bagel.client.BagelClient;
import com.bagel.client.module.settings.CycleSetting;
import com.bagel.client.modules.render.ItemESP;
import com.bagel.client.modules.render.MobESP;
import com.bagel.client.modules.render.PlayerESP;
import com.bagel.client.modules.render.StorageESP;
import com.bagel.client.theme.ColorMode;
import com.bagel.client.theme.ColorModeContext;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import net.minecraft.client.font.TextRenderer.TextLayerType;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

public final class RenderUtils {
   public static int espFillAlpha = 60;
   private static int batchLines;
   private static final Matrix4f IDENTITY = new Matrix4f();

   private RenderUtils() {
   }

   private static PlayerESP esp() {
      return (PlayerESP)BagelClient.MODULES.getByName("PlayerESP");
   }

   private static Vec3d getLerpedPos(PlayerEntity entity, float partialTicks) {
      Vec3d camera = getCameraPos();
      double x = MathHelper.method_16436(partialTicks, entity.field_6014, entity.method_23317()) - camera.field_1352;
      double y = MathHelper.method_16436(partialTicks, entity.field_6036, entity.method_23318()) - camera.field_1351;
      double z = MathHelper.method_16436(partialTicks, entity.field_5969, entity.method_23321()) - camera.field_1350;
      return new Vec3d(x, y, z);
   }

   private static Vec3d getLerpedPos(LivingEntity entity, float partialTicks) {
      Vec3d camera = getCameraPos();
      double x = MathHelper.method_16436(partialTicks, entity.field_6014, entity.method_23317()) - camera.field_1352;
      double y = MathHelper.method_16436(partialTicks, entity.field_6036, entity.method_23318()) - camera.field_1351;
      double z = MathHelper.method_16436(partialTicks, entity.field_5969, entity.method_23321()) - camera.field_1350;
      return new Vec3d(x, y, z);
   }

   private static Vec3d getCameraPos() {
      Camera camera = BagelClient.MC.field_1773.method_19418();
      return camera.method_19326();
   }

   private static Vec3d getLookVec(Camera camera) {
      double yawRad = Math.toRadians(camera.method_19330());
      double pitchRad = Math.toRadians(camera.method_19329());
      double x = -Math.sin(yawRad) * Math.cos(pitchRad);
      double y = -Math.sin(pitchRad);
      double z = Math.cos(yawRad) * Math.cos(pitchRad);
      return new Vec3d(x, y, z);
   }

   private static boolean isBehindCamera(Vec3d look, double x, double y, double z) {
      return x * look.field_1352 + y * look.field_1351 + z * look.field_1350 < 0.0;
   }

   private static boolean isBoxBehindCamera(Vec3d look, float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
      double cx = (minX + maxX) / 2.0F;
      double cy = (minY + maxY) / 2.0F;
      double cz = (minZ + maxZ) / 2.0F;
      double ex = (maxX - minX) / 2.0F;
      double ey = (maxY - minY) / 2.0F;
      double ez = (maxZ - minZ) / 2.0F;
      double diag = Math.sqrt(ex * ex + ey * ey + ez * ez);
      return cx * look.field_1352 + cy * look.field_1351 + cz * look.field_1350 + diag < 0.0;
   }

   private static Vec3d safeLookVec() {
      Camera camera = BagelClient.MC.field_1773.method_19418();
      return camera == null ? null : getLookVec(camera);
   }

   public static void drawEspBoxes(MatrixStack matrices, List<PlayerEntity> players, float partialTicks, boolean healthMode) {
      PlayerESP esp = esp();
      if (esp != null) {
         beginLines();
         Matrix4f matrix = matrices.method_23760().method_23761();
         Tessellator tessellator = RenderSystem.renderThreadTesselator();
         BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);
         Vec3d look = safeLookVec();

         for (PlayerEntity player : players) {
            int color = esp.getColor(player, healthMode);
            int r = color >> 16 & 0xFF;
            int g = color >> 8 & 0xFF;
            int b = color & 0xFF;
            int a = color >> 24 & 0xFF;
            Vec3d pos = getLerpedPos(player, partialTicks);
            float half = player.method_17681() / 2.0F + 0.1F;
            float height = player.method_17682() + 0.1F;
            float minX = (float)pos.field_1352 - half;
            float minY = (float)pos.field_1351;
            float minZ = (float)pos.field_1350 - half;
            float maxX = (float)pos.field_1352 + half;
            float maxY = (float)pos.field_1351 + height;
            float maxZ = (float)pos.field_1350 + half;
            if (look == null || !isBoxBehindCamera(look, minX, minY, minZ, maxX, maxY, maxZ)) {
               line(buffer, matrix, minX, minY, minZ, maxX, minY, minZ, r, g, b, a);
               line(buffer, matrix, maxX, minY, minZ, maxX, minY, maxZ, r, g, b, a);
               line(buffer, matrix, maxX, minY, maxZ, minX, minY, maxZ, r, g, b, a);
               line(buffer, matrix, minX, minY, maxZ, minX, minY, minZ, r, g, b, a);
               line(buffer, matrix, minX, maxY, minZ, maxX, maxY, minZ, r, g, b, a);
               line(buffer, matrix, maxX, maxY, minZ, maxX, maxY, maxZ, r, g, b, a);
               line(buffer, matrix, maxX, maxY, maxZ, minX, maxY, maxZ, r, g, b, a);
               line(buffer, matrix, minX, maxY, maxZ, minX, maxY, minZ, r, g, b, a);
               line(buffer, matrix, minX, minY, minZ, minX, maxY, minZ, r, g, b, a);
               line(buffer, matrix, maxX, minY, minZ, maxX, maxY, minZ, r, g, b, a);
               line(buffer, matrix, maxX, minY, maxZ, maxX, maxY, maxZ, r, g, b, a);
               line(buffer, matrix, minX, minY, maxZ, minX, maxY, maxZ, r, g, b, a);
            }
         }

         endLines(buffer);
      }
   }

   public static void drawEspTracers(MatrixStack matrices, List<PlayerEntity> players, float partialTicks, boolean healthMode) {
      PlayerESP esp = esp();
      if (esp != null) {
         Camera camera = BagelClient.MC.field_1773.method_19418();
         Vec3d look = getLookVec(camera);
         Vec3d start = look.method_1021(4.0);
         beginLines();
         Matrix4f matrix = matrices.method_23760().method_23761();
         Tessellator tessellator = RenderSystem.renderThreadTesselator();
         BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);

         for (PlayerEntity player : players) {
            int color = tracerColor(esp.getTracerColor(), esp.getColor(player, healthMode));
            int r = color >> 16 & 0xFF;
            int g = color >> 8 & 0xFF;
            int b = color & 0xFF;
            int a = color >> 24 & 0xFF;
            Vec3d pos = getLerpedPos(player, partialTicks);
            Vec3d end = new Vec3d(pos.field_1352, pos.field_1351 + player.method_17682() / 2.0F, pos.field_1350);
            if (!isBehindCamera(look, end.field_1352, end.field_1351, end.field_1350)) {
               line(
                  buffer,
                  matrix,
                  (float)start.field_1352,
                  (float)start.field_1351,
                  (float)start.field_1350,
                  (float)end.field_1352,
                  (float)end.field_1351,
                  (float)end.field_1350,
                  r,
                  g,
                  b,
                  a
               );
            }
         }

         endLines(buffer);
      }
   }

   public static void drawEspTracersAnimated(
      MatrixStack matrices, List<PlayerEntity> players, float partialTicks, PlayerESP esp, ColorModeContext ctx, ColorMode mode
   ) {
      if (esp != null) {
         Camera camera = BagelClient.MC.field_1773.method_19418();
         Vec3d look = getLookVec(camera);
         Vec3d start = look.method_1021(4.0);
         beginLines();
         Matrix4f matrix = matrices.method_23760().method_23761();
         Tessellator tessellator = RenderSystem.renderThreadTesselator();
         BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);
         int idx = 0;

         for (PlayerEntity player : players) {
            ctx.targetIndex = idx++;
            int color = mode.resolve(ctx);
            int r = color >> 16 & 0xFF;
            int g = color >> 8 & 0xFF;
            int b = color & 0xFF;
            int a = color >> 24 & 0xFF;
            Vec3d pos = getLerpedPos(player, partialTicks);
            Vec3d end = new Vec3d(pos.field_1352, pos.field_1351 + player.method_17682() / 2.0F, pos.field_1350);
            if (!isBehindCamera(look, end.field_1352, end.field_1351, end.field_1350)) {
               line(
                  buffer,
                  matrix,
                  (float)start.field_1352,
                  (float)start.field_1351,
                  (float)start.field_1350,
                  (float)end.field_1352,
                  (float)end.field_1351,
                  (float)end.field_1350,
                  r,
                  g,
                  b,
                  a
               );
            }
         }

         endLines(buffer);
      }
   }

   public static void drawEspBoxesAnimated(MatrixStack matrices, List<PlayerEntity> players, float partialTicks, ColorModeContext ctx, ColorMode mode) {
      beginLines();
      Matrix4f matrix = matrices.method_23760().method_23761();
      Tessellator tessellator = RenderSystem.renderThreadTesselator();
      BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);
      Vec3d look = safeLookVec();
      int idx = 0;

      for (PlayerEntity player : players) {
         ctx.targetIndex = idx++;
         int color = mode.resolve(ctx);
         int r = color >> 16 & 0xFF;
         int g = color >> 8 & 0xFF;
         int b = color & 0xFF;
         int a = color >> 24 & 0xFF;
         Vec3d pos = getLerpedPos(player, partialTicks);
         float half = player.method_17681() / 2.0F + 0.1F;
         float height = player.method_17682() + 0.1F;
         float minX = (float)pos.field_1352 - half;
         float minY = (float)pos.field_1351;
         float minZ = (float)pos.field_1350 - half;
         float maxX = (float)pos.field_1352 + half;
         float maxY = (float)pos.field_1351 + height;
         float maxZ = (float)pos.field_1350 + half;
         if (look == null || !isBoxBehindCamera(look, minX, minY, minZ, maxX, maxY, maxZ)) {
            line(buffer, matrix, minX, minY, minZ, maxX, minY, minZ, r, g, b, a);
            line(buffer, matrix, maxX, minY, minZ, maxX, minY, maxZ, r, g, b, a);
            line(buffer, matrix, maxX, minY, maxZ, minX, minY, maxZ, r, g, b, a);
            line(buffer, matrix, minX, minY, maxZ, minX, minY, minZ, r, g, b, a);
            line(buffer, matrix, minX, maxY, minZ, maxX, maxY, minZ, r, g, b, a);
            line(buffer, matrix, maxX, maxY, minZ, maxX, maxY, maxZ, r, g, b, a);
            line(buffer, matrix, maxX, maxY, maxZ, minX, maxY, maxZ, r, g, b, a);
            line(buffer, matrix, minX, maxY, maxZ, minX, maxY, minZ, r, g, b, a);
            line(buffer, matrix, minX, minY, minZ, minX, maxY, minZ, r, g, b, a);
            line(buffer, matrix, maxX, minY, minZ, maxX, maxY, minZ, r, g, b, a);
            line(buffer, matrix, maxX, minY, maxZ, maxX, maxY, maxZ, r, g, b, a);
            line(buffer, matrix, minX, minY, maxZ, minX, maxY, maxZ, r, g, b, a);
         }
      }

      endLines(buffer);
   }

   private static void line(BufferBuilder buffer, Matrix4f matrix, float x1, float y1, float z1, float x2, float y2, float z2, int r, int g, int b, int a) {
      batchLines++;
      buffer.method_22918(matrix, x1, y1, z1).method_1336(r, g, b, a);
      buffer.method_22918(matrix, x2, y2, z2).method_1336(r, g, b, a);
   }

   private static StorageESP storageEsp() {
      return (StorageESP)BagelClient.MODULES.getByName("StorageESP");
   }

   public static void drawFilledBox(MatrixStack matrices, Camera camera, BlockPos pos, int color) {
      try {
         Vec3d camPos = getCameraPos();
         double x = pos.method_10263() - camPos.field_1352;
         double y = pos.method_10264() - camPos.field_1351;
         double z = pos.method_10260() - camPos.field_1350;
         GL11.glEnable(3042);
         GL11.glBlendFunc(770, 771);
         GL11.glDisable(2929);
         GL11.glDisable(2884);
         Matrix4f matrix = matrices.method_23760().method_23761();
         Tessellator tessellator = RenderSystem.renderThreadTesselator();
         BufferBuilder buffer = tessellator.method_60827(DrawMode.field_27382, VertexFormats.field_1576);
         int r = color >> 16 & 0xFF;
         int g = color >> 8 & 0xFF;
         int b = color & 0xFF;
         int a = color >> 24 & 0xFF;
         if (a == 0) {
            a = 60;
         }

         float minX = (float)x;
         float minY = (float)y;
         float minZ = (float)z;
         float maxX = (float)x + 1.0F;
         float maxY = (float)y + 1.0F;
         float maxZ = (float)z + 1.0F;
         buffer.method_22918(matrix, minX, minY, minZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, maxX, minY, minZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, maxX, maxY, minZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, minX, maxY, minZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, minX, minY, maxZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, minX, maxY, maxZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, maxX, maxY, maxZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, maxX, minY, maxZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, minX, maxY, minZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, maxX, maxY, minZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, maxX, maxY, maxZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, minX, maxY, maxZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, minX, minY, minZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, minX, minY, maxZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, maxX, minY, maxZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, maxX, minY, minZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, minX, minY, minZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, minX, maxY, minZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, minX, maxY, maxZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, minX, minY, maxZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, maxX, minY, minZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, maxX, minY, maxZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, maxX, maxY, maxZ).method_1336(r, g, b, a);
         buffer.method_22918(matrix, maxX, maxY, minZ).method_1336(r, g, b, a);
         BufferRenderer.method_43433(buffer.method_60800());
         GL11.glEnable(2929);
         GL11.glEnable(2884);
         GL11.glDisable(3042);
      } catch (Exception var24) {
      }
   }

   public static void drawFilledAndOutlinedBox(MatrixStack matrices, Camera camera, BlockPos pos, int color) {
      int fillColor = color & 16777215 | 1006632960;
      drawFilledBox(matrices, camera, pos, fillColor);
      renderBlockOutline(matrices, camera, pos, color);
   }

   private static void beginLines() {
      batchLines = 0;
      RenderSystem.setShader(GameRenderer::method_34540);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableDepthTest();
      RenderSystem.disableCull();
      RenderSystem.lineWidth(2.5F);
   }

   private static void endLines(BufferBuilder buffer) {
      if (batchLines == 0) {
         buffer.method_22918(IDENTITY, 0.0F, 0.0F, 0.0F).method_1336(0, 0, 0, 0);
         buffer.method_22918(IDENTITY, 0.0F, 0.0F, 0.0F).method_1336(0, 0, 0, 0);
      }

      BufferRenderer.method_43433(buffer.method_60800());
      RenderSystem.enableDepthTest();
      RenderSystem.enableCull();
      RenderSystem.disableBlend();
   }

   private static void safeEndLines(BufferBuilder buffer) {
      try {
         if (buffer != null) {
            if (batchLines == 0) {
               buffer.method_22918(IDENTITY, 0.0F, 0.0F, 0.0F).method_1336(0, 0, 0, 0);
               buffer.method_22918(IDENTITY, 0.0F, 0.0F, 0.0F).method_1336(0, 0, 0, 0);
            }

            BufferRenderer.method_43433(buffer.method_60800());
         }
      } catch (Throwable var5) {
      } finally {
         RenderSystem.enableDepthTest();
         RenderSystem.enableCull();
         RenderSystem.disableBlend();
      }
   }

   private static void drawFill(
      BufferBuilder buffer, Matrix4f matrix, float minX, float minY, float minZ, float maxX, float maxY, float maxZ, int r, int g, int b, int fillAlpha
   ) {
      if (fillAlpha > 0) {
         buffer.method_22918(matrix, minX, minY, minZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, maxX, minY, minZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, maxX, maxY, minZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, minX, maxY, minZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, minX, minY, maxZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, maxX, minY, maxZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, maxX, maxY, maxZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, minX, maxY, maxZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, minX, maxY, minZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, maxX, maxY, minZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, maxX, maxY, maxZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, minX, maxY, maxZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, minX, minY, minZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, maxX, minY, minZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, maxX, minY, maxZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, minX, minY, maxZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, minX, minY, minZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, minX, maxY, minZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, minX, maxY, maxZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, minX, minY, maxZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, maxX, minY, minZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, maxX, maxY, minZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, maxX, maxY, maxZ).method_1336(r, g, b, fillAlpha);
         buffer.method_22918(matrix, maxX, minY, maxZ).method_1336(r, g, b, fillAlpha);
      }
   }

   private static void drawBox(
      BufferBuilder buffer, Matrix4f matrix, float minX, float minY, float minZ, float maxX, float maxY, float maxZ, int r, int g, int b, int a
   ) {
      if (espFillAlpha > 0) {
         drawFill(buffer, matrix, minX, minY, minZ, maxX, maxY, maxZ, r, g, b, espFillAlpha);
      }

      line(buffer, matrix, minX, minY, minZ, maxX, minY, minZ, r, g, b, a);
      line(buffer, matrix, maxX, minY, minZ, maxX, minY, maxZ, r, g, b, a);
      line(buffer, matrix, maxX, minY, maxZ, minX, minY, maxZ, r, g, b, a);
      line(buffer, matrix, minX, minY, maxZ, minX, minY, minZ, r, g, b, a);
      line(buffer, matrix, minX, maxY, minZ, maxX, maxY, minZ, r, g, b, a);
      line(buffer, matrix, maxX, maxY, minZ, maxX, maxY, maxZ, r, g, b, a);
      line(buffer, matrix, maxX, maxY, maxZ, minX, maxY, maxZ, r, g, b, a);
      line(buffer, matrix, minX, maxY, maxZ, minX, maxY, minZ, r, g, b, a);
      line(buffer, matrix, minX, minY, minZ, minX, maxY, minZ, r, g, b, a);
      line(buffer, matrix, maxX, minY, minZ, maxX, maxY, minZ, r, g, b, a);
      line(buffer, matrix, maxX, minY, maxZ, maxX, maxY, maxZ, r, g, b, a);
      line(buffer, matrix, minX, minY, maxZ, minX, maxY, maxZ, r, g, b, a);
   }

   public static void drawStorageBoxes(MatrixStack matrices, List<StorageESP.StorageEntry> entries) {
      StorageESP esp = storageEsp();
      if (esp != null) {
         if (espFillAlpha > 0) {
            try {
               GL11.glEnable(3042);
               GL11.glBlendFunc(770, 771);
               GL11.glDisable(2929);
               GL11.glDisable(2884);
               RenderSystem.setShader(GameRenderer::method_34540);
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
               Matrix4f fm = matrices.method_23760().method_23761();
               Tessellator ft = RenderSystem.renderThreadTesselator();
               BufferBuilder fb = ft.method_60827(DrawMode.field_27382, VertexFormats.field_1576);
               Vec3d cam = getCameraPos();
               Vec3d look = safeLookVec();
               boolean has = false;

               for (StorageESP.StorageEntry entry : entries) {
                  int c = esp.getColor(entry);
                  int r = c >> 16 & 0xFF;
                  int g = c >> 8 & 0xFF;
                  int b = c & 0xFF;
                  float minX = entry.pos.method_10263() - (float)cam.field_1352;
                  float minY = entry.pos.method_10264() - (float)cam.field_1351;
                  float minZ = entry.pos.method_10260() - (float)cam.field_1350;
                  float maxX = minX + 1.0F;
                  float maxY = minY + 1.0F;
                  float maxZ = minZ + 1.0F;
                  if (look == null || !isBoxBehindCamera(look, minX, minY, minZ, maxX, maxY, maxZ)) {
                     drawFill(fb, fm, minX, minY, minZ, maxX, maxY, maxZ, r, g, b, espFillAlpha);
                     has = true;
                  }
               }

               if (has) {
                  BufferRenderer.method_43433(fb.method_60800());
               }

               GL11.glEnable(2929);
               GL11.glEnable(2884);
               GL11.glDisable(3042);
            } catch (Exception var21) {
            }
         }

         beginLines();
         Matrix4f matrix = matrices.method_23760().method_23761();
         Tessellator tessellator = RenderSystem.renderThreadTesselator();
         BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);
         Vec3d camera = getCameraPos();
         Vec3d look = safeLookVec();

         for (StorageESP.StorageEntry entry : entries) {
            int color = esp.getColor(entry);
            int r = color >> 16 & 0xFF;
            int g = color >> 8 & 0xFF;
            int b = color & 0xFF;
            int a = color >> 24 & 0xFF;
            if (a == 0) {
               a = 220;
            }

            float minX = entry.pos.method_10263() - (float)camera.field_1352;
            float minY = entry.pos.method_10264() - (float)camera.field_1351;
            float minZ = entry.pos.method_10260() - (float)camera.field_1350;
            float maxX = minX + 1.0F;
            float maxY = minY + 1.0F;
            float maxZ = minZ + 1.0F;
            if (look == null || !isBoxBehindCamera(look, minX, minY, minZ, maxX, maxY, maxZ)) {
               line(buffer, matrix, minX, minY, minZ, maxX, minY, minZ, r, g, b, a);
               line(buffer, matrix, maxX, minY, minZ, maxX, minY, maxZ, r, g, b, a);
               line(buffer, matrix, maxX, minY, maxZ, minX, minY, maxZ, r, g, b, a);
               line(buffer, matrix, minX, minY, maxZ, minX, minY, minZ, r, g, b, a);
               line(buffer, matrix, minX, maxY, minZ, maxX, maxY, minZ, r, g, b, a);
               line(buffer, matrix, maxX, maxY, minZ, maxX, maxY, maxZ, r, g, b, a);
               line(buffer, matrix, maxX, maxY, maxZ, minX, maxY, maxZ, r, g, b, a);
               line(buffer, matrix, minX, maxY, maxZ, minX, maxY, minZ, r, g, b, a);
               line(buffer, matrix, minX, minY, minZ, minX, maxY, minZ, r, g, b, a);
               line(buffer, matrix, maxX, minY, minZ, maxX, maxY, minZ, r, g, b, a);
               line(buffer, matrix, maxX, minY, maxZ, maxX, maxY, maxZ, r, g, b, a);
               line(buffer, matrix, minX, minY, maxZ, minX, maxY, maxZ, r, g, b, a);
            }
         }

         endLines(buffer);
      }
   }

   public static void drawStorageTracers(MatrixStack matrices, List<StorageESP.StorageEntry> entries) {
      StorageESP esp = storageEsp();
      if (esp != null) {
         Camera camera = BagelClient.MC.field_1773.method_19418();
         Vec3d look = getLookVec(camera);
         Vec3d start = look.method_1021(4.0);
         Vec3d cameraPos = getCameraPos();
         beginLines();
         Matrix4f matrix = matrices.method_23760().method_23761();
         Tessellator tessellator = RenderSystem.renderThreadTesselator();
         BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);

         for (StorageESP.StorageEntry entry : entries) {
            int color = tracerColor(esp.getTracerColor(), esp.getColor(entry));
            int r = color >> 16 & 0xFF;
            int g = color >> 8 & 0xFF;
            int b = color & 0xFF;
            int a = color >> 24 & 0xFF;
            Vec3d end = new Vec3d(
               entry.pos.method_10263() + 0.5 - cameraPos.field_1352,
               entry.pos.method_10264() + 0.5 - cameraPos.field_1351,
               entry.pos.method_10260() + 0.5 - cameraPos.field_1350
            );
            if (!isBehindCamera(look, end.field_1352, end.field_1351, end.field_1350)) {
               line(
                  buffer,
                  matrix,
                  (float)start.field_1352,
                  (float)start.field_1351,
                  (float)start.field_1350,
                  (float)end.field_1352,
                  (float)end.field_1351,
                  (float)end.field_1350,
                  r,
                  g,
                  b,
                  a
               );
            }
         }

         endLines(buffer);
      }
   }

   public static void drawStorageBoxesAnimated(MatrixStack matrices, List<StorageESP.StorageEntry> entries, ColorModeContext ctx, ColorMode mode) {
      if (espFillAlpha > 0) {
         try {
            GL11.glEnable(3042);
            GL11.glBlendFunc(770, 771);
            GL11.glDisable(2929);
            GL11.glDisable(2884);
            RenderSystem.setShader(GameRenderer::method_34540);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            Matrix4f fm = matrices.method_23760().method_23761();
            Tessellator ft = RenderSystem.renderThreadTesselator();
            BufferBuilder fb = ft.method_60827(DrawMode.field_27382, VertexFormats.field_1576);
            Vec3d cam = getCameraPos();
            Vec3d look = safeLookVec();
            int idx = 0;
            boolean has = false;

            for (StorageESP.StorageEntry entry : entries) {
               ctx.targetIndex = idx++;
               int c = mode.resolve(ctx);
               int r = c >> 16 & 0xFF;
               int g = c >> 8 & 0xFF;
               int b = c & 0xFF;
               float minX = entry.pos.method_10263() - (float)cam.field_1352;
               float minY = entry.pos.method_10264() - (float)cam.field_1351;
               float minZ = entry.pos.method_10260() - (float)cam.field_1350;
               float maxX = minX + 1.0F;
               float maxY = minY + 1.0F;
               float maxZ = minZ + 1.0F;
               if (look == null || !isBoxBehindCamera(look, minX, minY, minZ, maxX, maxY, maxZ)) {
                  drawFill(fb, fm, minX, minY, minZ, maxX, maxY, maxZ, r, g, b, espFillAlpha);
                  has = true;
               }
            }

            if (has) {
               BufferRenderer.method_43433(fb.method_60800());
            }

            GL11.glEnable(2929);
            GL11.glEnable(2884);
            GL11.glDisable(3042);
         } catch (Exception var23) {
         }
      }

      beginLines();
      Matrix4f matrix = matrices.method_23760().method_23761();
      Tessellator tessellator = RenderSystem.renderThreadTesselator();
      BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);
      Vec3d camera = getCameraPos();
      Vec3d look = safeLookVec();
      int idx = 0;

      for (StorageESP.StorageEntry entry : entries) {
         ctx.targetIndex = idx++;
         int color = mode.resolve(ctx);
         int r = color >> 16 & 0xFF;
         int g = color >> 8 & 0xFF;
         int b = color & 0xFF;
         int a = color >> 24 & 0xFF;
         if (a == 0) {
            a = 220;
         }

         float minX = entry.pos.method_10263() - (float)camera.field_1352;
         float minY = entry.pos.method_10264() - (float)camera.field_1351;
         float minZ = entry.pos.method_10260() - (float)camera.field_1350;
         float maxX = minX + 1.0F;
         float maxY = minY + 1.0F;
         float maxZ = minZ + 1.0F;
         if (look == null || !isBoxBehindCamera(look, minX, minY, minZ, maxX, maxY, maxZ)) {
            line(buffer, matrix, minX, minY, minZ, maxX, minY, minZ, r, g, b, a);
            line(buffer, matrix, maxX, minY, minZ, maxX, minY, maxZ, r, g, b, a);
            line(buffer, matrix, maxX, minY, maxZ, minX, minY, maxZ, r, g, b, a);
            line(buffer, matrix, minX, minY, maxZ, minX, minY, minZ, r, g, b, a);
            line(buffer, matrix, minX, maxY, minZ, maxX, maxY, minZ, r, g, b, a);
            line(buffer, matrix, maxX, maxY, minZ, maxX, maxY, maxZ, r, g, b, a);
            line(buffer, matrix, maxX, maxY, maxZ, minX, maxY, maxZ, r, g, b, a);
            line(buffer, matrix, minX, maxY, maxZ, minX, maxY, minZ, r, g, b, a);
            line(buffer, matrix, minX, minY, minZ, minX, maxY, minZ, r, g, b, a);
            line(buffer, matrix, maxX, minY, minZ, maxX, maxY, minZ, r, g, b, a);
            line(buffer, matrix, maxX, minY, maxZ, maxX, maxY, maxZ, r, g, b, a);
            line(buffer, matrix, minX, minY, maxZ, minX, maxY, maxZ, r, g, b, a);
         }
      }

      endLines(buffer);
   }

   public static void drawStorageTracersAnimated(MatrixStack matrices, List<StorageESP.StorageEntry> entries, ColorModeContext ctx, ColorMode mode) {
      Camera camera = BagelClient.MC.field_1773.method_19418();
      Vec3d look = getLookVec(camera);
      Vec3d start = look.method_1021(4.0);
      beginLines();
      Matrix4f matrix = matrices.method_23760().method_23761();
      Tessellator tessellator = RenderSystem.renderThreadTesselator();
      BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);
      Vec3d cameraPos = getCameraPos();
      int idx = 0;

      for (StorageESP.StorageEntry entry : entries) {
         ctx.targetIndex = idx++;
         int color = mode.resolve(ctx);
         int r = color >> 16 & 0xFF;
         int g = color >> 8 & 0xFF;
         int b = color & 0xFF;
         int a = color >> 24 & 0xFF;
         double ex = entry.pos.method_10263() + 0.5 - cameraPos.field_1352;
         double ez;
         double ey;
         if (!isBehindCamera(look, ex, ey = entry.pos.method_10264() + 0.5 - cameraPos.field_1351, ez = entry.pos.method_10260() + 0.5 - cameraPos.field_1350)) {
            line(buffer, matrix, (float)start.field_1352, (float)start.field_1351, (float)start.field_1350, (float)ex, (float)ey, (float)ez, r, g, b, a);
         }
      }

      endLines(buffer);
   }

   public static void drawItemBoxes(MatrixStack matrices, List<ItemEntity> items, float partialTicks) {
      beginLines();
      Matrix4f matrix = matrices.method_23760().method_23761();
      Tessellator tessellator = RenderSystem.renderThreadTesselator();
      BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);
      Vec3d camera = getCameraPos();
      Vec3d look = safeLookVec();

      for (ItemEntity item : items) {
         int color = -1426733758;
         int r = color >> 16 & 0xFF;
         int g = color >> 8 & 0xFF;
         int b = color & 0xFF;
         int a = color >> 24 & 0xFF;
         double x = item.method_23317() - camera.field_1352;
         double y = item.method_23318() - camera.field_1351;
         double z = item.method_23321() - camera.field_1350;
         double half = item.method_17681() / 2.0F + 0.05;
         double height = item.method_17682() + 0.1;
         if (look == null
            || !isBoxBehindCamera(look, (float)(x - half), (float)(y - 0.05), (float)(z - half), (float)(x + half), (float)(y + height), (float)(z + half))) {
            drawBox(
               buffer, matrix, (float)(x - half), (float)(y - 0.05), (float)(z - half), (float)(x + half), (float)(y + height), (float)(z + half), r, g, b, a
            );
         }
      }

      endLines(buffer);
   }

   public static void drawItemTracers(MatrixStack matrices, List<ItemEntity> items, float partialTicks) {
      Camera camera = BagelClient.MC.field_1773.method_19418();
      Vec3d look = getLookVec(camera);
      Vec3d start = look.method_1021(4.0);
      Vec3d cameraPos = getCameraPos();
      beginLines();
      Matrix4f matrix = matrices.method_23760().method_23761();
      Tessellator tessellator = RenderSystem.renderThreadTesselator();
      BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);

      for (ItemEntity item : items) {
         ItemESP itemEsp = itemEspModule();
         int color = tracerColor(itemEsp == null ? null : itemEsp.getTracerColor(), -1426733758);
         int r = color >> 16 & 0xFF;
         int g = color >> 8 & 0xFF;
         int b = color & 0xFF;
         int a = color >> 24 & 0xFF;
         Vec3d end = new Vec3d(
            item.method_23317() - cameraPos.field_1352,
            item.method_23318() + item.method_17682() / 2.0F - cameraPos.field_1351,
            item.method_23321() - cameraPos.field_1350
         );
         if (!isBehindCamera(look, end.field_1352, end.field_1351, end.field_1350)) {
            line(
               buffer,
               matrix,
               (float)start.field_1352,
               (float)start.field_1351,
               (float)start.field_1350,
               (float)end.field_1352,
               (float)end.field_1351,
               (float)end.field_1350,
               r,
               g,
               b,
               a
            );
         }
      }

      endLines(buffer);
   }

   public static void drawItemBoxesAnimated(MatrixStack matrices, List<ItemEntity> items, float partialTicks, ColorModeContext ctx, ColorMode mode) {
      beginLines();
      Matrix4f matrix = matrices.method_23760().method_23761();
      Tessellator tessellator = RenderSystem.renderThreadTesselator();
      BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);
      Vec3d camera = getCameraPos();
      Vec3d look = safeLookVec();
      int idx = 0;

      for (ItemEntity item : items) {
         ctx.targetIndex = idx++;
         int color = mode.resolve(ctx);
         int r = color >> 16 & 0xFF;
         int g = color >> 8 & 0xFF;
         int b = color & 0xFF;
         int a = color >> 24 & 0xFF;
         double x = item.method_23317() - camera.field_1352;
         double y = item.method_23318() - camera.field_1351;
         double z = item.method_23321() - camera.field_1350;
         double half = item.method_17681() / 2.0F + 0.05;
         double height = item.method_17682() + 0.1;
         if (look == null
            || !isBoxBehindCamera(look, (float)(x - half), (float)(y - 0.05), (float)(z - half), (float)(x + half), (float)(y + height), (float)(z + half))) {
            drawBox(
               buffer, matrix, (float)(x - half), (float)(y - 0.05), (float)(z - half), (float)(x + half), (float)(y + height), (float)(z + half), r, g, b, a
            );
         }
      }

      endLines(buffer);
   }

   public static void drawItemTracersAnimated(MatrixStack matrices, List<ItemEntity> items, float partialTicks, ColorModeContext ctx, ColorMode mode) {
      Camera camera = BagelClient.MC.field_1773.method_19418();
      Vec3d look = getLookVec(camera);
      Vec3d start = look.method_1021(4.0);
      beginLines();
      Matrix4f matrix = matrices.method_23760().method_23761();
      Tessellator tessellator = RenderSystem.renderThreadTesselator();
      BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);
      Vec3d cameraPos = getCameraPos();
      int idx = 0;

      for (ItemEntity item : items) {
         ctx.targetIndex = idx++;
         int color = mode.resolve(ctx);
         int r = color >> 16 & 0xFF;
         int g = color >> 8 & 0xFF;
         int b = color & 0xFF;
         int a = color >> 24 & 0xFF;
         double ex = item.method_23317() - cameraPos.field_1352;
         double ez;
         double ey;
         if (!isBehindCamera(look, ex, ey = item.method_23318() - cameraPos.field_1351, ez = item.method_23321() - cameraPos.field_1350)) {
            line(buffer, matrix, (float)start.field_1352, (float)start.field_1351, (float)start.field_1350, (float)ex, (float)ey, (float)ez, r, g, b, a);
         }
      }

      endLines(buffer);
   }

   public static void drawBaseBeacon(MatrixStack matrices, double x, double y, double z, int color) {
      int r = color >> 16 & 0xFF;
      int g = color >> 8 & 0xFF;
      int b = color & 0xFF;
      int a = color >> 24 & 0xFF;
      beginLines();
      Matrix4f matrix = matrices.method_23760().method_23761();
      Tessellator tessellator = RenderSystem.renderThreadTesselator();
      BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);
      Vec3d camera = getCameraPos();
      double relX = x - camera.field_1352;
      double relY = y - camera.field_1351;
      double relZ = z - camera.field_1350;
      drawBox(
         buffer,
         matrix,
         (float)(relX - 0.5),
         (float)(relY - 0.5),
         (float)(relZ - 0.5),
         (float)(relX + 0.5),
         (float)(relY + 0.5),
         (float)(relZ + 0.5),
         r,
         g,
         b,
         a
      );
      line(buffer, matrix, (float)(relX - 0.5), (float)relY, (float)(relZ - 0.5), (float)(relX - 0.5), (float)(relY + 72.0), (float)(relZ - 0.5), r, g, b, a);
      line(buffer, matrix, (float)(relX + 0.5), (float)relY, (float)(relZ + 0.5), (float)(relX + 0.5), (float)(relY + 72.0), (float)(relZ + 0.5), r, g, b, a);
      endLines(buffer);
   }

   private static MobESP mobEsp() {
      return (MobESP)BagelClient.MODULES.getByName("MobESP");
   }

   private static Vec3d getLerpedEntityPos(LivingEntity entity, float partialTicks) {
      Vec3d camera = getCameraPos();
      double x = MathHelper.method_16436(partialTicks, entity.field_6014, entity.method_23317()) - camera.field_1352;
      double y = MathHelper.method_16436(partialTicks, entity.field_6036, entity.method_23318()) - camera.field_1351;
      double z = MathHelper.method_16436(partialTicks, entity.field_5969, entity.method_23321()) - camera.field_1350;
      return new Vec3d(x, y, z);
   }

   public static void drawMobBoxes(MatrixStack matrices, List<LivingEntity> mobs, float partialTicks) {
      MobESP esp = mobEsp();
      if (esp != null) {
         beginLines();
         Matrix4f matrix = matrices.method_23760().method_23761();
         Tessellator tessellator = RenderSystem.renderThreadTesselator();
         BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);
         Vec3d look = safeLookVec();

         for (LivingEntity mob : mobs) {
            int color = esp.getColor(mob);
            int r = color >> 16 & 0xFF;
            int g = color >> 8 & 0xFF;
            int b = color & 0xFF;
            int a = color >> 24 & 0xFF;
            Vec3d pos = getLerpedEntityPos(mob, partialTicks);
            float half = mob.method_17681() / 2.0F + 0.1F;
            float height = mob.method_17682() + 0.1F;
            if (look == null
               || !isBoxBehindCamera(
                  look,
                  (float)pos.field_1352 - half,
                  (float)pos.field_1351,
                  (float)pos.field_1350 - half,
                  (float)pos.field_1352 + half,
                  (float)pos.field_1351 + height,
                  (float)pos.field_1350 + half
               )) {
               drawBox(
                  buffer,
                  matrix,
                  (float)pos.field_1352 - half,
                  (float)pos.field_1351,
                  (float)pos.field_1350 - half,
                  (float)pos.field_1352 + half,
                  (float)pos.field_1351 + height,
                  (float)pos.field_1350 + half,
                  r,
                  g,
                  b,
                  a
               );
            }
         }

         endLines(buffer);
      }
   }

   public static void drawMobTracers(MatrixStack matrices, List<LivingEntity> mobs, float partialTicks) {
      MobESP esp = mobEsp();
      if (esp != null) {
         Camera camera = BagelClient.MC.field_1773.method_19418();
         Vec3d look = getLookVec(camera);
         Vec3d start = look.method_1021(4.0);
         beginLines();
         Matrix4f matrix = matrices.method_23760().method_23761();
         Tessellator tessellator = RenderSystem.renderThreadTesselator();
         BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);

         for (LivingEntity mob : mobs) {
            int color = tracerColor(esp.getTracerColor(), esp.getColor(mob));
            int r = color >> 16 & 0xFF;
            int g = color >> 8 & 0xFF;
            int b = color & 0xFF;
            int a = color >> 24 & 0xFF;
            Vec3d pos = getLerpedEntityPos(mob, partialTicks);
            Vec3d end = new Vec3d(pos.field_1352, pos.field_1351 + mob.method_17682() / 2.0F, pos.field_1350);
            if (!isBehindCamera(look, end.field_1352, end.field_1351, end.field_1350)) {
               line(
                  buffer,
                  matrix,
                  (float)start.field_1352,
                  (float)start.field_1351,
                  (float)start.field_1350,
                  (float)end.field_1352,
                  (float)end.field_1351,
                  (float)end.field_1350,
                  r,
                  g,
                  b,
                  a
               );
            }
         }

         endLines(buffer);
      }
   }

   public static void drawMobBoxesAnimated(MatrixStack matrices, List<LivingEntity> mobs, float partialTicks, ColorModeContext ctx, ColorMode mode) {
      beginLines();
      Matrix4f matrix = matrices.method_23760().method_23761();
      Tessellator tessellator = RenderSystem.renderThreadTesselator();
      BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);
      Vec3d look = safeLookVec();
      int idx = 0;

      for (LivingEntity mob : mobs) {
         ctx.targetIndex = idx++;
         int color = mode.resolve(ctx);
         int r = color >> 16 & 0xFF;
         int g = color >> 8 & 0xFF;
         int b = color & 0xFF;
         int a = color >> 24 & 0xFF;
         Vec3d pos = getLerpedPos(mob, partialTicks);
         float half = mob.method_17681() / 2.0F + 0.1F;
         float height = mob.method_17682() + 0.1F;
         float minX = (float)pos.field_1352 - half;
         float minY = (float)pos.field_1351;
         float minZ = (float)pos.field_1350 - half;
         float maxX = (float)pos.field_1352 + half;
         float maxY = (float)pos.field_1351 + height;
         float maxZ = (float)pos.field_1350 + half;
         if (look == null || !isBoxBehindCamera(look, minX, minY, minZ, maxX, maxY, maxZ)) {
            line(buffer, matrix, minX, minY, minZ, maxX, minY, minZ, r, g, b, a);
            line(buffer, matrix, maxX, minY, minZ, maxX, minY, maxZ, r, g, b, a);
            line(buffer, matrix, maxX, minY, maxZ, minX, minY, maxZ, r, g, b, a);
            line(buffer, matrix, minX, minY, maxZ, minX, minY, minZ, r, g, b, a);
            line(buffer, matrix, minX, maxY, minZ, maxX, maxY, minZ, r, g, b, a);
            line(buffer, matrix, maxX, maxY, minZ, maxX, maxY, maxZ, r, g, b, a);
            line(buffer, matrix, maxX, maxY, maxZ, minX, maxY, maxZ, r, g, b, a);
            line(buffer, matrix, minX, maxY, maxZ, minX, maxY, minZ, r, g, b, a);
            line(buffer, matrix, minX, minY, minZ, minX, maxY, minZ, r, g, b, a);
            line(buffer, matrix, maxX, minY, minZ, maxX, maxY, minZ, r, g, b, a);
            line(buffer, matrix, maxX, minY, maxZ, maxX, maxY, maxZ, r, g, b, a);
            line(buffer, matrix, minX, minY, maxZ, minX, maxY, maxZ, r, g, b, a);
         }
      }

      endLines(buffer);
   }

   public static void drawMobTracersAnimated(MatrixStack matrices, List<LivingEntity> mobs, float partialTicks, ColorModeContext ctx, ColorMode mode) {
      Camera camera = BagelClient.MC.field_1773.method_19418();
      Vec3d look = getLookVec(camera);
      Vec3d start = look.method_1021(4.0);
      beginLines();
      Matrix4f matrix = matrices.method_23760().method_23761();
      Tessellator tessellator = RenderSystem.renderThreadTesselator();
      BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);
      int idx = 0;

      for (LivingEntity mob : mobs) {
         ctx.targetIndex = idx++;
         int color = mode.resolve(ctx);
         int r = color >> 16 & 0xFF;
         int g = color >> 8 & 0xFF;
         int b = color & 0xFF;
         int a = color >> 24 & 0xFF;
         Vec3d pos = getLerpedPos(mob, partialTicks);
         Vec3d end = new Vec3d(pos.field_1352, pos.field_1351 + mob.method_17682() / 2.0F, pos.field_1350);
         if (!isBehindCamera(look, end.field_1352, end.field_1351, end.field_1350)) {
            line(
               buffer,
               matrix,
               (float)start.field_1352,
               (float)start.field_1351,
               (float)start.field_1350,
               (float)end.field_1352,
               (float)end.field_1351,
               (float)end.field_1350,
               r,
               g,
               b,
               a
            );
         }
      }

      endLines(buffer);
   }

   public static int tracerColor(CycleSetting setting, int defaultColor) {
      if (setting != null && !setting.isSelected("Default")) {
         int alpha = defaultColor >>> 24 & 0xFF;
         if (setting.isSelected("Rainbow")) {
            double pos = System.currentTimeMillis() % 6000L / 6000.0;
            return ColorUtil.rainbow(pos, alpha / 255.0F);
         } else {
            int rgb = namedColorRgb(setting.getSelected());
            return rgb < 0 ? defaultColor : alpha << 24 | rgb;
         }
      } else {
         return defaultColor;
      }
   }

   private static int namedColorRgb(String name) {
      switch (name) {
         case "White":
            return 16777215;
         case "Red":
            return 14699580;
         case "Orange":
            return 15241532;
         case "Yellow":
            return 16106818;
         case "Green":
            return 5950566;
         case "Aqua":
            return 5032150;
         case "Blue":
            return 5013462;
         case "Purple":
            return 10115798;
         case "Pink":
            return 14047912;
         default:
            return -1;
      }
   }

   private static ItemESP itemEspModule() {
      return (ItemESP)BagelClient.MODULES.getByName("ItemESP");
   }

   public static void drawWorldLabel(MatrixStack matrices, int chunkX, int chunkZ, double worldY, String text, int color) {
      Vec3d camera = getCameraPos();
      matrices.method_22903();
      matrices.method_22904((chunkX << 4) + 8.0 - camera.field_1352, worldY - camera.field_1351, (chunkZ << 4) + 8.0 - camera.field_1350);
      matrices.method_22907(BagelClient.MC.field_1773.method_19418().method_23767());
      float s = 0.025F;
      matrices.method_22905(-s, -s, s);
      Matrix4f matrix = matrices.method_23760().method_23761();
      Immediate vcp = BagelClient.MC.method_22940().method_23000();
      float textWidth = BagelClient.MC.field_1772.method_1727(text);
      BagelClient.MC
         .field_1772
         .method_27521(text, -textWidth / 2.0F, 0.0F, ColorUtil.withAlpha(color, 0.92), true, matrix, vcp, TextLayerType.field_33994, 0, 15728880);
      matrices.method_22909();
   }

   public static void drawWorldCard(
      MatrixStack matrices, double worldX, double worldY, double worldZ, String title, String subtitle, int titleColor, int subColor
   ) {
      Vec3d camera = getCameraPos();
      matrices.method_22903();
      matrices.method_22904(worldX - camera.field_1352, worldY - camera.field_1351, worldZ - camera.field_1350);
      matrices.method_22907(BagelClient.MC.field_1773.method_19418().method_23767());
      float s = 0.025F;
      matrices.method_22905(-s, -s, s);
      Matrix4f matrix = matrices.method_23760().method_23761();
      Immediate vcp = BagelClient.MC.method_22940().method_23000();
      float titleWidth = BagelClient.MC.field_1772.method_1727(title);
      BagelClient.MC
         .field_1772
         .method_27521(title, -titleWidth / 2.0F, -4.0F, ColorUtil.withAlpha(titleColor, 0.92), true, matrix, vcp, TextLayerType.field_33994, 0, 15728880);
      if (subtitle != null && !subtitle.isEmpty()) {
         float subWidth = BagelClient.MC.field_1772.method_1727(subtitle);
         BagelClient.MC
            .field_1772
            .method_27521(subtitle, -subWidth / 2.0F, 6.0F, ColorUtil.withAlpha(subColor, 0.75), true, matrix, vcp, TextLayerType.field_33994, 0, 15728880);
      }

      matrices.method_22909();
   }

   public static void drawChunkBoundary(MatrixStack matrices, int baseX, int y, int baseZ, int color) {
      Vec3d camera = getCameraPos();
      int r = color >> 16 & 0xFF;
      int g = color >> 8 & 0xFF;
      int b = color & 0xFF;
      int a = color >> 24 & 0xFF;
      if (a == 0) {
         a = 150;
      }

      float x1 = (float)(baseX - camera.field_1352);
      float z1 = (float)(baseZ - camera.field_1350);
      float x2 = x1 + 16.0F;
      float z2 = z1 + 16.0F;
      float fy = (float)(y - camera.field_1351);
      beginLines();
      Matrix4f matrix = matrices.method_23760().method_23761();
      Tessellator tessellator = RenderSystem.renderThreadTesselator();
      BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);
      line(buffer, matrix, x1, fy, z1, x2, fy, z1, r, g, b, a);
      line(buffer, matrix, x2, fy, z1, x2, fy, z2, r, g, b, a);
      line(buffer, matrix, x2, fy, z2, x1, fy, z2, r, g, b, a);
      line(buffer, matrix, x1, fy, z2, x1, fy, z1, r, g, b, a);
      line(buffer, matrix, x1, fy + 1.0F, z1, x2, fy + 1.0F, z1, r, g, b, a);
      line(buffer, matrix, x2, fy + 1.0F, z1, x2, fy + 1.0F, z2, r, g, b, a);
      line(buffer, matrix, x2, fy + 1.0F, z2, x1, fy + 1.0F, z2, r, g, b, a);
      line(buffer, matrix, x1, fy + 1.0F, z2, x1, fy + 1.0F, z1, r, g, b, a);
      line(buffer, matrix, x1, fy, z1, x1, fy + 1.0F, z1, r, g, b, a);
      line(buffer, matrix, x2, fy, z1, x2, fy + 1.0F, z1, r, g, b, a);
      line(buffer, matrix, x2, fy, z2, x2, fy + 1.0F, z2, r, g, b, a);
      line(buffer, matrix, x1, fy, z2, x1, fy + 1.0F, z2, r, g, b, a);
      endLines(buffer);
   }

   public static void flushWorldText() {
      try {
         BagelClient.MC.method_22940().method_23000().method_22993();
      } catch (Exception var1) {
      }
   }

   public static void renderChams(MatrixStack matrices, Camera camera, List<Entity> targets, int color, boolean throughWalls) {
      if (!targets.isEmpty()) {
         Vec3d camPos = camera.method_19326();
         batchLines = 0;
         RenderSystem.setShader(GameRenderer::method_34540);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         if (throughWalls) {
            RenderSystem.disableDepthTest();
         } else {
            RenderSystem.enableDepthTest();
         }

         RenderSystem.disableCull();
         RenderSystem.lineWidth(2.5F);
         Tessellator tessellator = RenderSystem.renderThreadTesselator();
         BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);
         int r = color >> 16 & 0xFF;
         int g = color >> 8 & 0xFF;
         int b = color & 0xFF;
         int a = color >> 24 & 0xFF;

         for (Entity entity : targets) {
            if (entity != null) {
               try {
                  double ox = entity.method_23317() - camPos.field_1352;
                  double oy = entity.method_23318() - camPos.field_1351;
                  double oz = entity.method_23321() - camPos.field_1350;
                  double w = entity.method_17681() * 0.5;
                  double h = entity.method_17682();
                  matrices.method_22903();
                  matrices.method_22904(ox - w, oy, oz - w);
                  Matrix4f m = matrices.method_23760().method_23761();
                  drawBox(buffer, m, (float)(-w), 0.0F, (float)(-w), (float)w, (float)h, (float)w, r, g, b, a);
                  matrices.method_22909();
               } catch (Exception var25) {
               }
            }
         }

         if (batchLines == 0) {
            buffer.method_22918(IDENTITY, 0.0F, 0.0F, 0.0F).method_1336(0, 0, 0, 0);
            buffer.method_22918(IDENTITY, 0.0F, 0.0F, 0.0F).method_1336(0, 0, 0, 0);
         }

         BufferRenderer.method_43433(buffer.method_60800());
         RenderSystem.enableDepthTest();
         RenderSystem.enableCull();
         RenderSystem.disableBlend();
      }
   }

   public static void renderTrajectory(MatrixStack matrices, Camera camera, List<Vec3d> points, int color) {
      if (points.size() >= 2) {
         Vec3d camPos = camera.method_19326();
         batchLines = 0;
         RenderSystem.setShader(GameRenderer::method_34540);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableDepthTest();
         RenderSystem.disableCull();
         RenderSystem.lineWidth(2.5F);
         Tessellator tessellator = RenderSystem.renderThreadTesselator();
         BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);
         Matrix4f matrix = matrices.method_23760().method_23761();
         int r = color >> 16 & 0xFF;
         int g = color >> 8 & 0xFF;
         int b = color & 0xFF;
         int a = color >> 24 & 0xFF;

         for (int i = 0; i < points.size() - 1; i++) {
            Vec3d p1 = points.get(i);
            Vec3d p2 = points.get(i + 1);
            line(
               buffer,
               matrix,
               (float)(p1.field_1352 - camPos.field_1352),
               (float)(p1.field_1351 - camPos.field_1351),
               (float)(p1.field_1350 - camPos.field_1350),
               (float)(p2.field_1352 - camPos.field_1352),
               (float)(p2.field_1351 - camPos.field_1351),
               (float)(p2.field_1350 - camPos.field_1350),
               r,
               g,
               b,
               a
            );
         }

         endLines(buffer);
      }
   }

   public static void renderHoleBox(MatrixStack matrices, Camera camera, BlockPos pos, int color) {
      Vec3d camPos = camera.method_19326();
      double ox = pos.method_10263() - camPos.field_1352;
      double oy = pos.method_10264() - camPos.field_1351;
      double oz = pos.method_10260() - camPos.field_1350;
      batchLines = 0;
      RenderSystem.setShader(GameRenderer::method_34540);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.enableDepthTest();
      RenderSystem.disableCull();
      RenderSystem.lineWidth(2.5F);
      Tessellator tessellator = RenderSystem.renderThreadTesselator();
      BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);
      Matrix4f matrix = matrices.method_23760().method_23761();
      int r = color >> 16 & 0xFF;
      int g = color >> 8 & 0xFF;
      int b = color & 0xFF;
      int a = color >> 24 & 0xFF;
      drawBox(buffer, matrix, (float)ox, (float)oy, (float)oz, (float)(ox + 1.0), (float)(oy + 1.0), (float)(oz + 1.0), r, g, b, a);
      endLines(buffer);
   }

   public static void renderBlockOutline(MatrixStack matrices, Camera camera, BlockPos pos, int color) {
      Vec3d camPos = camera.method_19326();
      double ox = pos.method_10263() - camPos.field_1352;
      double oy = pos.method_10264() - camPos.field_1351;
      double oz = pos.method_10260() - camPos.field_1350;
      batchLines = 0;
      RenderSystem.setShader(GameRenderer::method_34540);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableDepthTest();
      RenderSystem.disableCull();
      RenderSystem.lineWidth(2.5F);
      Tessellator tessellator = RenderSystem.renderThreadTesselator();
      BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);
      Matrix4f matrix = matrices.method_23760().method_23761();
      int r = color >> 16 & 0xFF;
      int g = color >> 8 & 0xFF;
      int b = color & 0xFF;
      int a = color >> 24 & 0xFF;
      float margin = 0.002F;
      drawBox(
         buffer,
         matrix,
         (float)ox - margin,
         (float)oy - margin,
         (float)oz - margin,
         (float)(ox + 1.0) + margin,
         (float)(oy + 1.0) + margin,
         (float)(oz + 1.0) + margin,
         r,
         g,
         b,
         a
      );
      endLines(buffer);
   }

   public static void drawWorldRing(MatrixStack matrices, double worldX, double worldY, double worldZ, double radius, int color) {
      Vec3d camera = getCameraPos();
      double cx = worldX - camera.field_1352;
      double cy = worldY - camera.field_1351;
      double cz = worldZ - camera.field_1350;
      int r = color >> 16 & 0xFF;
      int g = color >> 8 & 0xFF;
      int b = color & 0xFF;
      int a = color >> 24 & 0xFF;
      if (a == 0) {
         a = 150;
      }

      beginLines();
      Matrix4f matrix = matrices.method_23760().method_23761();
      Tessellator tessellator = RenderSystem.renderThreadTesselator();
      BufferBuilder buffer = tessellator.method_60827(DrawMode.field_29344, VertexFormats.field_1576);
      int segments = 32;
      float prevX = (float)(cx + radius);
      float prevZ = (float)cz;

      for (int i = 1; i <= segments; i++) {
         double angle = (double)i / segments * Math.PI * 2.0;
         float x = (float)(cx + Math.cos(angle) * radius);
         float z = (float)(cz + Math.sin(angle) * radius);
         line(buffer, matrix, prevX, (float)cy, prevZ, x, (float)cy, z, r, g, b, a);
         prevX = x;
         prevZ = z;
      }

      endLines(buffer);
   }

   public static void fillChunkQuad(MatrixStack matrices, int baseX, double y, int baseZ, int color) {
      Vec3d camera = getCameraPos();
      int r = color >> 16 & 0xFF;
      int g = color >> 8 & 0xFF;
      int b = color & 0xFF;
      int a = color >> 24 & 0xFF;
      if (a == 0) {
         a = 80;
      }

      float fx0 = (float)(baseX - camera.field_1352);
      float fy = (float)(y - camera.field_1351);
      float fz0 = (float)(baseZ - camera.field_1350);
      float fx1 = (float)(baseX + 16 - camera.field_1352);
      float fz1 = (float)(baseZ + 16 - camera.field_1350);
      RenderSystem.setShader(GameRenderer::method_34540);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableCull();
      RenderSystem.disableDepthTest();
      Matrix4f matrix = matrices.method_23760().method_23761();
      Tessellator tessellator = RenderSystem.renderThreadTesselator();
      BufferBuilder buffer = tessellator.method_60827(DrawMode.field_27382, VertexFormats.field_1576);
      buffer.method_22918(matrix, fx0, fy, fz0).method_1336(r, g, b, a);
      buffer.method_22918(matrix, fx1, fy, fz0).method_1336(r, g, b, a);
      buffer.method_22918(matrix, fx1, fy, fz1).method_1336(r, g, b, a);
      buffer.method_22918(matrix, fx0, fy, fz1).method_1336(r, g, b, a);
      BufferRenderer.method_43433(buffer.method_60800());
      RenderSystem.enableDepthTest();
      RenderSystem.enableCull();
   }
}
