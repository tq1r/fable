package dev.fable.client.mixin;

import dev.fable.client.FableClient;
import dev.fable.client.modules.render.HealthTags;
import dev.fable.client.modules.render.Nametags;
import dev.fable.client.util.NameSanitizer;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
   @Inject(method = "updateRenderState", at = @At("RETURN"), require = 0)
   private void fable$nametagState(Entity entity, EntityRenderState state, float partialTicks, CallbackInfo ci) {
      Nametags nametags = Nametags.get();
      if (nametags != null) {
         state.squaredDistanceToCamera = nametags.clampDistance(state.squaredDistanceToCamera);
         if (nametags.isSeeThroughForced()) {
            state.sneaking = false;
         }
      }

      if (entity instanceof PlayerEntity && FableClient.MC.player != null && entity != FableClient.MC.player) {
         String name = entity.getName().getString();
         if (NameSanitizer.shouldHideOther(name)) {
            state.displayName = Text.literal("***");
         }
      }
   }

   @Inject(method = "updateRenderState", at = @At("RETURN"), require = 0)
   private void fable$healthTags(Entity entity, EntityRenderState state, float partialTicks, CallbackInfo ci) {
      if (entity == null || FableClient.MC.player == null) {
         return;
      }

      if (!HealthTags.shouldShowHealth()) {
         return;
      }

      if (!(entity instanceof LivingEntity living)) {
         return;
      }

      if (entity == FableClient.MC.player) {
         return;
      }

      try {
         float health = living.getHealth() + living.getAbsorptionAmount();
         float maxHealth = living.getMaxHealth();
         Text original = state.displayName;
         if (original == null) {
            original = living.getName();
         }

         MutableText withHp = Text.literal("").append(original).append(Text.literal(String.format(" [%.1f/%.1f]", health, maxHealth)));
         state.displayName = withHp;
      } catch (Exception e) {
         FableClient.LOGGER.debug("[EntityRendererMixin] suppressed Exception", e);
      }
   }
}
