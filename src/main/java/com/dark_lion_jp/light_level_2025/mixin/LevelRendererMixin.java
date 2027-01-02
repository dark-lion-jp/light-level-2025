package com.dark_lion_jp.light_level_2025.mixin;

import com.dark_lion_jp.light_level_2025.LLWorldRenderer;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VisibleRegion;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class LevelRendererMixin {

  // Build 9 used WorldRenderEvents.LAST, at the return of the main render pass.
  // In 1.14.4 translucency follows particles and weather, before clouds and the hand.
  private static final String RENDER_LAYER = "Lnet/minecraft/client/render/WorldRenderer;"
      + "renderLayer(Lnet/minecraft/client/render/RenderLayer;"
      + "Lnet/minecraft/client/render/Camera;)I";

  @Inject(method = "renderCenter", at = @At(value = "INVOKE", target = RENDER_LAYER,
      ordinal = 3, shift = At.Shift.AFTER), require = 1)
  private void afterMainPass(CallbackInfo ci, @Local Camera camera,
      @Local VisibleRegion frustum) {
    LLWorldRenderer.render(camera, frustum);
  }
}
