package com.dark_lion_jp.light_level_2025.mixin;

import net.minecraft.client.gui.widget.AbstractButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractButtonWidget.class)
public interface WidgetAccessor {
  @Accessor("height")
  int lightLevel2025$getHeight();
}
