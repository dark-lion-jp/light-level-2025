package com.dark_lion_jp.light_level_2025.mixin;

import com.dark_lion_jp.light_level_2025.LLWorldRenderer;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {

  // After entities, block entities, particles, the block outline and gizmos are submitted
  // (where Fabric API fires COLLECT_SUBMITS), with the same pose stack.
  @Inject(method = "submitFeatures", at = @At("RETURN"))
  private void submitLightLevels(LevelRenderState levelState, SubmitNodeCollector submitNodes,
      boolean renderBlockOutline, CallbackInfo ci, @Local PoseStack poseStack) {
    LLWorldRenderer.render(levelState, poseStack, submitNodes);
  }
}
