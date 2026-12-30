package com.dark_lion_jp.light_level_2025;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Arrays;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.KeyMapping;

public class LightLevel2025 implements ClientModInitializer {

  private static final String TOGGLE_KEY_BIND = "key.light_level_2025.toggle";
  private static KeyMapping keyToggle;

  private static Config config;

  private static boolean enabled;

  public static void handleInputEvents() {
    while (keyToggle.consumeClick()) {
      enabled = !enabled;
    }
  }

  public static Config getConfig() {
    return config;
  }

  /** Replaces the settings in use; the renderer picks them up at its next extraction. */
  public static void setConfig(Config newConfig) {
    config = newConfig;
    LLWorldRenderer.requestRefresh();
  }

  public static boolean isEnabled() {
    return enabled;
  }

  /**
   * Appends the toggle key to the game's key list once, so the controls screen lists it and
   * options.txt loads and saves its binding.
   *
   * @param keyMappings The key list of the game options.
   * @return The key list including the toggle key.
   */
  public static KeyMapping[] withToggleKeyMapping(KeyMapping[] keyMappings) {
    if (keyToggle == null) {
      return keyMappings;
    }
    for (KeyMapping keyMapping : keyMappings) {
      if (keyMapping == keyToggle) {
        return keyMappings;
      }
    }
    KeyMapping[] withToggle = Arrays.copyOf(keyMappings, keyMappings.length + 1);
    withToggle[keyMappings.length] = keyToggle;
    return withToggle;
  }

  @Override
  public void onInitializeClient() {
    config = new Config().load();

    // Client entrypoints run before the game options are created and loaded.
    keyToggle = new KeyMapping(TOGGLE_KEY_BIND, InputConstants.KEY_F9,
        KeyMapping.Category.GAMEPLAY);
  }
}
