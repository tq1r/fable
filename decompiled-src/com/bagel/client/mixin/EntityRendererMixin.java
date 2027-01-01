package com.bagel.client.mixin;

import com.bagel.client.BagelClient;
import com.bagel.client.modules.render.HealthTags;
import com.bagel.client.modules.render.Nametags;
import com.bagel.client.util.NameSanitizer;
import net.minecraft.class_124;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_2561;
import net.minecraft.class_327;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_5250;
import net.minecraft.class_897;
import net.minecraft.class_898;
import net.minecraft.class_327.class_6415;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(class_897.class)
public class EntityRendererMixin {
   @Redirect(
      method = "method_3926(Lnet/minecraft/class_1297;Lnet/minecraft/class_2561;Lnet/minecraft/class_4587;Lnet/minecraft/class_4597;IF)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/class_898;method_23168(Lnet/minecraft/class_1297;)D")
   )
   private double bagel$nametagDistance(class_898 dispatcher, class_1297 entity) {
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
   private boolean bagel$nametagSeeThrough(class_1297 entity) {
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
   private class_2561 bagel$hideOtherName(class_1297 entity) {
      class_2561 original = entity.method_5476();
      if (entity instanceof class_1657 && BagelClient.MC.field_1724 != null && entity != BagelClient.MC.field_1724) {
         String name = entity.method_5477().getString();
         if (NameSanitizer.shouldHideOther(name)) {
            return class_2561.method_43470("***");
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
      class_1297 entity, class_2561 text, class_4587 matrices, class_4597 vertexConsumers, int light, float tickDelta, CallbackInfo ci
   ) {
      if (HealthTags.shouldShowHealth()) {
         if (entity instanceof class_1309 living) {
            float health = living.method_6032() + living.method_6067();
            float maxHealth = living.method_6063();
            String healthText = String.format("%.1f/%.1f", health, maxHealth);
            class_5250 ht = class_2561.method_43470(healthText).method_27692(class_124.field_1061);
            matrices.method_22903();
            matrices.method_22904(0.0, 0.3, 0.0);
            matrices.method_22905(-0.025F, -0.025F, -0.025F);
            class_327 textRenderer = ((class_897)this).method_3932();
            float textWidth = textRenderer.method_27525(ht);
            textRenderer.method_30882(
               ht, -textWidth / 2.0F, -16.0F, -2565924, false, matrices.method_23760().method_23761(), vertexConsumers, class_6415.field_33994, 0, light
            );
            matrices.method_22909();
         }
      }
   }
}
