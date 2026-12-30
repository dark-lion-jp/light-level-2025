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

  // Same point as AFTER_ENTITIES, before the block entity pass in the main render lambda.
  @Inject(method = "method_62214", at = @At(value = "CONSTANT", args = "stringValue=blockentities"))
  private void afterEntities(CallbackInfo ci, @Local(argsOnly = true) Camera camera,
      @Local(argsOnly = true) Frustum frustum, @Local MatrixStack matrices) {
    LLWorldRenderer.render(matrices, camera, frustum);
  }
}
