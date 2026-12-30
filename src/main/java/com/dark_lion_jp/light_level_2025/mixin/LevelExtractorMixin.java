package com.dark_lion_jp.light_level_2025.mixin;

import com.dark_lion_jp.light_level_2025.LLWorldRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class LevelExtractorMixin {

  @Shadow
  @Final
  private LevelRenderState levelRenderState;

  // After the whole level state is extracted (where Fabric API fires END_EXTRACTION).
  @Inject(method = "extractLevel", at = @At("RETURN"))
  private void extractLightLevels(CallbackInfo ci) {
    LLWorldRenderer.extract(levelRenderState);
  }
}
