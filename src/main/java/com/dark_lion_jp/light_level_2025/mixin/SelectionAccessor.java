package com.dark_lion_jp.light_level_2025.mixin;

import net.minecraft.client.util.SelectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(SelectionManager.class)
public interface SelectionAccessor {
  @Accessor("selectionStart")
  void lightLevel2025$setCursor(int position);

  @Accessor("selectionEnd")
  void lightLevel2025$setAnchor(int position);

  @Invoker("insert")
  void lightLevel2025$insert(String text);
}
