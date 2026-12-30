package com.dark_lion_jp.light_level_2025.mixin;

import net.minecraft.client.gui.components.MultiLineEditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

// In 26.2 only the builder exposes the text color. Validation updates it after construction.
@Mixin(MultiLineEditBox.class)
public interface MultiLineEditBoxAccessor {
  @Mutable
  @Accessor("textColor")
  void lightLevel2025$setTextColor(int color);
}
