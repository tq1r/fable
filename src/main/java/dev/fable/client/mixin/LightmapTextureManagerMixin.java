package dev.fable.client.mixin;

import dev.fable.client.FableClient;
import dev.fable.client.modules.render.Fullbright;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightmapTextureManager.class)
public class LightmapTextureManagerMixin {
   @Redirect(method = "update(F)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;hasStatusEffect(Lnet/minecraft/registry/entry/RegistryEntry;)Z"))
   private boolean onHasStatusEffect(ClientPlayerEntity player, RegistryEntry<StatusEffect> effect) {
      Fullbright fullbright = (Fullbright)FableClient.MODULES.getByName("Fullbright");
      return fullbright != null && effect == StatusEffects.NIGHT_VISION && fullbright.isNightVisionForced() ? true : player.hasStatusEffect(effect);
   }
}
