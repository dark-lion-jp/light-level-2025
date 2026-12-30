package com.dark_lion_jp.light_level_2025;

import java.util.List;

/**
 * Light level labels attached to a level render state: written at the end of extraction and read
 * when the frame's submits are collected. Implemented on the level render state by a mixin.
 */
public interface LightLevelRenderState {

  List<?> light_level_2025$getLabels();

  void light_level_2025$setLabels(List<?> labels);
}
