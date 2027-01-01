package com.dark_lion_jp.light_level_2025.mixin;

import com.dark_lion_jp.light_level_2025.LightLevel2025;
import net.minecraft.client.options.KeyBinding;
import net.minecraft.client.options.GameOptions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameOptions.class)
public class OptionsMixin {

  @Mutable
  @Shadow
  @Final
  public KeyBinding[] keysAll;

  // Before options.txt is read, so a remapped toggle key is restored and saved like vanilla keys.
  @Inject(method = "load()V", at = @At("HEAD"))
  private void addToggleKeyBinding(CallbackInfo ci) {
    keysAll = LightLevel2025.withToggleKeyBinding(keysAll);
  }
}
