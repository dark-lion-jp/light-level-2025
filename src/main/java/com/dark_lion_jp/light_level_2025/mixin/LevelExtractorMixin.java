package com.dark_lion_jp.light_level_2025.mixin;

import com.dark_lion_jp.light_level_2025.LLWorldRenderer;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.state.WorldRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public class LevelExtractorMixin {

  @Shadow @Final private WorldRenderState worldRenderState;

  // In 1.21.11 the world border is the last extraction before END_EXTRACTION.
  @Inject(method = "render", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
      target = "Lnet/minecraft/client/render/WorldBorderRendering;updateRenderState("
          + "Lnet/minecraft/world/border/WorldBorder;FLnet/minecraft/util/math/Vec3d;"
          + "DLnet/minecraft/client/render/state/WorldBorderRenderState;)V"))
  private void extractLightLevels(CallbackInfo ci, @Local Frustum frustum) {
    LLWorldRenderer.extract(worldRenderState, frustum);
  }
}
