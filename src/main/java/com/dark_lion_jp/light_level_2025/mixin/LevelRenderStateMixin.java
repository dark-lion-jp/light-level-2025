package com.dark_lion_jp.light_level_2025.mixin;

import com.dark_lion_jp.light_level_2025.LightLevelRenderState;
import java.util.List;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderState.class)
public class LevelRenderStateMixin implements LightLevelRenderState {

  @Unique
  private List<?> light_level_2025$labels;

  @Override
  public List<?> light_level_2025$getLabels() {
    return light_level_2025$labels;
  }

  @Override
  public void light_level_2025$setLabels(List<?> labels) {
    light_level_2025$labels = labels;
  }

  // The labels belong to one extracted frame and are dropped with the rest of its state.
  @Inject(method = "reset", at = @At("TAIL"))
  private void clearLabels(CallbackInfo ci) {
    light_level_2025$labels = null;
  }
}
