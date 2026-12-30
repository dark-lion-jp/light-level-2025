package com.dark_lion_jp.light_level_2025.mixin;

import com.dark_lion_jp.light_level_2025.LLWorldRenderer;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.state.WorldRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public class LevelRendererMixin {

  // Keep the 1.21.9 draw point between entity and block entity submission.
  @Inject(method = "method_62214", at = @At(value = "CONSTANT", args = "stringValue=submitBlockEntities"))
  private void drawLightLevels(CallbackInfo ci, @Local(argsOnly = true) WorldRenderState state,
      @Local MatrixStack matrices, @Local(ordinal = 0) VertexConsumerProvider.Immediate consumers) {
    LLWorldRenderer.render(state, matrices, consumers);
  }
}
