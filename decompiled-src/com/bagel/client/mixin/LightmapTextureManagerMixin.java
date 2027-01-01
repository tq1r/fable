package com.bagel.client.mixin;

import com.bagel.client.BagelClient;
import com.bagel.client.modules.render.Fullbright;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.entry.RegistryEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightmapTextureManager.class)
public class LightmapTextureManagerMixin {
   @Redirect(method = "method_3313(F)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/class_746;method_6059(Lnet/minecraft/class_6880;)Z"))
   private boolean onHasStatusEffect(ClientPlayerEntity player, RegistryEntry<StatusEffect> effect) {
      Fullbright fullbright = (Fullbright)BagelClient.MODULES.getByName("Fullbright");
      return fullbright != null && effect == StatusEffects.field_5925 && fullbright.isNightVisionForced() ? true : player.method_6059(effect);
   }
}
