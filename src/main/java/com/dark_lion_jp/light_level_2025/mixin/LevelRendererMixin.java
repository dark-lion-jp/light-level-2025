package com.dark_lion_jp.light_level_2025.mixin;

import com.dark_lion_jp.light_level_2025.LLWorldRenderer;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public class LevelRendererMixin {

  // Build 9 used WorldRenderEvents.LAST, at the return of the main render pass.
  // In 1.21.1 the tripwire layer ends that pass in both graphics paths, before particles.
  private static final String RENDER_LAYER = "Lnet/minecraft/client/render/WorldRenderer;"
      + "renderLayer(Lnet/minecraft/client/render/RenderLayer;"
      + "Lnet/minecraft/client/util/math/MatrixStack;DDDLnet/minecraft/util/math/Matrix4f;)V";

  @Inject(method = "render", at = {
      @At(value = "INVOKE", target = RENDER_LAYER, ordinal = 4, shift = At.Shift.AFTER),
      @At(value = "INVOKE", target = RENDER_LAYER, ordinal = 6, shift = At.Shift.AFTER)
  }, require = 2)
  private void afterMainPass(CallbackInfo ci, @Local(argsOnly = true) Camera camera,
      @Local Frustum frustum, @Local(argsOnly = true) MatrixStack matrices) {
    LLWorldRenderer.render(matrices, camera, frustum);
  }
}
