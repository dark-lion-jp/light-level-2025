package com.dark_lion_jp.light_level_2025.mixin;

import com.dark_lion_jp.light_level_2025.LLWorldRenderer;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.state.WorldRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public class WorldRendererMixin {

  // Fabric API for 1.21.9 lacks AFTER_ENTITIES. Use its original point in the main render pass.
  @Inject(method = "method_62214", at = @At(value = "CONSTANT", args = "stringValue=submitBlockEntities"))
  private void renderLightLevels(CallbackInfo ci, @Local MatrixStack matrices,
      @Local(argsOnly = true) WorldRenderState state, @Local(argsOnly = true) Frustum frustum) {
    LLWorldRenderer.render(matrices, state.cameraRenderState, frustum);
  }
}
