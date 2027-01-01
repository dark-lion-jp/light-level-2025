package com.dark_lion_jp.light_level_2025;

import io.github.prospector.modmenu.api.ConfigScreenFactory;
import io.github.prospector.modmenu.api.ModMenuApi;

/**
 * Optional Mod Menu entrypoint ("modmenu" in fabric.mod.json). Fabric Loader instantiates it only
 * when Mod Menu asks for it, so the mod still starts without Mod Menu installed.
 */
public class ModMenuIntegration implements ModMenuApi {

  @Override
  public ConfigScreenFactory<?> getModConfigScreenFactory() {
    return LLConfigScreen::new;
  }
}
