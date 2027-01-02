package com.dark_lion_jp.light_level_2025.mixin;

import net.minecraft.client.gui.menu.PauseMenuScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PauseMenuScreen.class, priority = 900)
public abstract class PauseMenuScreenMixin {

  // Mod Menu 1.7.18 injects at the return of this 1.14.1 helper.
  // In 1.14 init builds the buttons inline. Keep the target below Mod Menu's priority.
  private void method_20543() {
  }

  @Inject(method = "init", at = @At("RETURN"))
  private void finishMenu(CallbackInfo ci) {
    method_20543();
  }
}
