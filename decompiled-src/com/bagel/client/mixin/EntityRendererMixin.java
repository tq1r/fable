package com.bagel.client.mixin;

import com.bagel.client.BagelClient;
import com.bagel.client.modules.render.HealthTags;
import com.bagel.client.modules.render.Nametags;
import com.bagel.client.util.NameSanitizer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.font.TextRenderer.TextLayerType;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
   @Redirect(
      method = "method_3926(Lnet/minecraft/class_1297;Lnet/minecraft/class_2561;Lnet/minecraft/class_4587;Lnet/minecraft/class_4597;IF)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/class_898;method_23168(Lnet/minecraft/class_1297;)D")
   )
   private double bagel$nametagDistance(EntityRenderDispatcher dispatcher, Entity entity) {
      double distanceSq = dispatcher.method_23168(entity);
      Nametags nametags = Nametags.get();
      if (nametags != null) {
         distanceSq = nametags.clampDistance(distanceSq);
      }

      return distanceSq;
   }

   @Redirect(
      method = "method_3926(Lnet/minecraft/class_1297;Lnet/minecraft/class_2561;Lnet/minecraft/class_4587;Lnet/minecraft/class_4597;IF)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/class_1297;method_21751()Z")
   )
   private boolean bagel$nametagSeeThrough(Entity entity) {
      boolean sneaky = entity.method_21751();
      if (!sneaky) {
         return false;
      }

      Nametags nametags = Nametags.get();
      return nametags == null || !nametags.isSeeThroughForced();
   }

   @Redirect(
      method = "method_3936(Lnet/minecraft/class_1297;FFLnet/minecraft/class_4587;Lnet/minecraft/class_4597;I)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/class_1297;method_5476()Lnet/minecraft/class_2561;"),
      require = 0
   )
   private Text bagel$hideOtherName(Entity entity) {
      Text original = entity.method_5476();
      if (entity instanceof PlayerEntity && BagelClient.MC.field_1724 != null && entity != BagelClient.MC.field_1724) {
         String name = entity.method_5477().getString();
         if (NameSanitizer.shouldHideOther(name)) {
            return Text.method_43470("***");
         }
      }

      return original;
   }

   @Inject(
      at = @At("RETURN"),
      method = "method_3926(Lnet/minecraft/class_1297;Lnet/minecraft/class_2561;Lnet/minecraft/class_4587;Lnet/minecraft/class_4597;IF)V",
      require = 0
   )
   private void bagel$healthTags(
      Entity entity, Text text, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, float tickDelta, CallbackInfo ci
   ) {
      if (HealthTags.shouldShowHealth()) {
         if (entity instanceof LivingEntity living) {
            float health = living.method_6032() + living.method_6067();
            float maxHealth = living.method_6063();
            String healthText = String.format("%.1f/%.1f", health, maxHealth);
            MutableText ht = Text.method_43470(healthText).method_27692(Formatting.field_1061);
            matrices.method_22903();
            matrices.method_22904(0.0, 0.3, 0.0);
            matrices.method_22905(-0.025F, -0.025F, -0.025F);
            TextRenderer textRenderer = ((EntityRenderer)this).method_3932();
            float textWidth = textRenderer.method_27525(ht);
            textRenderer.method_30882(
               ht, -textWidth / 2.0F, -16.0F, -2565924, false, matrices.method_23760().method_23761(), vertexConsumers, TextLayerType.field_33994, 0, light
            );
            matrices.method_22909();
         }
      }
   }
}
