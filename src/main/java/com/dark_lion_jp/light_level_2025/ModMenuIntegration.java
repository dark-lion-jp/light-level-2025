package com.dark_lion_jp.light_level_2025;

import io.github.prospector.modmenu.api.ModMenuApi;
import java.util.function.Function;
import net.minecraft.client.gui.screen.Screen;

/**
 * Optional Mod Menu entrypoint ("modmenu" in fabric.mod.json). Fabric Loader instantiates it only
 * when Mod Menu asks for it, so the mod still starts without Mod Menu installed.
 */
public class ModMenuIntegration implements ModMenuApi {

  @Override
  public String getModId() {
    return "light-level-2025";
  }

  @Override
  public Function<Screen, ? extends Screen> getConfigScreenFactory() {
    return LLConfigScreen::new;
  }
}
