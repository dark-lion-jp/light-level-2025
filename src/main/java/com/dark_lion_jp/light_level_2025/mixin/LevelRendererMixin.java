package com.dark_lion_jp.light_level_2025.mixin;

import com.dark_lion_jp.light_level_2025.LLWorldRenderer;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {

  @Shadow
  @Final
  private SubmitNodeStorage submitNodeStorage;

  // Match COLLECT_SUBMITS in 26.1.2, just before the solid features are rendered.
  @Inject(method = "lambda$addMainPass$0", at = @At(value = "INVOKE_STRING",
      target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V",
      args = "ldc=renderSolidFeatures"))
  private void submitLightLevels(CallbackInfo ci, @Local(argsOnly = true) LevelRenderState levelState,
      @Local PoseStack poseStack) {
    LLWorldRenderer.render(levelState, poseStack, submitNodeStorage);
  }
}
