package com.dark_lion_jp.light_level_2025;

import java.util.Arrays;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;

public class LightLevel2025 implements ClientModInitializer {

  private static final String TOGGLE_KEY_BIND = "key.light_level_2025.toggle";
  private static KeyBinding keyToggle;

  private static Config config;

  private static boolean enabled;

  public static void handleInputEvents() {
    while (keyToggle.wasPressed()) {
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
   * @param allKeys The key list of the game options.
   * @return The key list including the toggle key.
   */
  public static KeyBinding[] withToggleKeyMapping(KeyBinding[] allKeys) {
    if (keyToggle == null) {
      return allKeys;
    }
    for (KeyBinding keyMapping : allKeys) {
      if (keyMapping == keyToggle) {
        return allKeys;
      }
    }
    KeyBinding[] withToggle = Arrays.copyOf(allKeys, allKeys.length + 1);
    withToggle[allKeys.length] = keyToggle;
    return withToggle;
  }

  @Override
  public void onInitializeClient() {
    config = new Config().load();

    // Client entrypoints run before the game options are created and loaded.
    keyToggle = new KeyBinding(TOGGLE_KEY_BIND, GLFW.GLFW_KEY_F9,
        KeyBinding.Category.GAMEPLAY);
  }
}
