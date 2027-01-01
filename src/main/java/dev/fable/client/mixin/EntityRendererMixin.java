package dev.fable.client.mixin;

import dev.fable.client.FableClient;
import dev.fable.client.modules.render.HealthTags;
import dev.fable.client.modules.render.Nametags;
import dev.fable.client.util.NameSanitizer;
import net.minecraft.util.Formatting;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.text.MutableText;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.font.TextRenderer.TextLayerType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
   @Redirect(
      method = "renderLabelIfPresent(Lnet/minecraft/entity/Entity;Lnet/minecraft/text/Text;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IF)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/EntityRenderDispatcher;getSquaredDistanceToCamera(Lnet/minecraft/entity/Entity;)D")
   )
   private double fable$nametagDistance(EntityRenderDispatcher dispatcher, Entity entity) {
      double distanceSq = dispatcher.getSquaredDistanceToCamera(entity);
      Nametags nametags = Nametags.get();
      if (nametags != null) {
         distanceSq = nametags.clampDistance(distanceSq);
      }

      return distanceSq;
   }

   @Redirect(
      method = "renderLabelIfPresent(Lnet/minecraft/entity/Entity;Lnet/minecraft/text/Text;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IF)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;isSneaky()Z")
   )
   private boolean fable$nametagSeeThrough(Entity entity) {
      boolean sneaky = entity.isSneaky();
      if (!sneaky) {
         return false;
      }

      Nametags nametags = Nametags.get();
      return nametags == null || !nametags.isSeeThroughForced();
   }

   @Redirect(
      method = "render(Lnet/minecraft/entity/Entity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getDisplayName()Lnet/minecraft/text/Text;"),
      require = 0
   )
   private Text fable$hideOtherName(Entity entity) {
      Text original = entity.getDisplayName();
      if (entity instanceof PlayerEntity && FableClient.MC.player != null && entity != FableClient.MC.player) {
         String name = entity.getName().getString();
         if (NameSanitizer.shouldHideOther(name)) {
            return Text.literal("***");
         }
      }

      return original;
   }

   @Inject(
      at = @At("RETURN"),
      method = "renderLabelIfPresent(Lnet/minecraft/entity/Entity;Lnet/minecraft/text/Text;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IF)V",
      require = 0
   )
   private void fable$healthTags(
      Entity entity, Text text, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, float tickDelta, CallbackInfo ci
   ) {
      if (HealthTags.shouldShowHealth()) {
         if (entity instanceof LivingEntity living) {
            float health = living.getHealth() + living.getAbsorptionAmount();
            float maxHealth = living.getMaxHealth();
            String healthText = String.format("%.1f/%.1f", health, maxHealth);
            MutableText ht = Text.literal(healthText).formatted(Formatting.RED);
            matrices.push();
            matrices.translate(0.0, 0.3, 0.0);
            matrices.scale(-0.025F, -0.025F, -0.025F);
            TextRenderer textRenderer = ((EntityRenderer)(Object)this).getTextRenderer();
            float textWidth = textRenderer.getWidth(ht);
            textRenderer.draw(
               ht, -textWidth / 2.0F, -16.0F, -2565924, false, matrices.peek().getPositionMatrix(), vertexConsumers, TextLayerType.SEE_THROUGH, 0, light
            );
            matrices.pop();
         }
      }
   }
}
