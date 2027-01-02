package com.dark_lion_jp.light_level_2025.mixin;

import net.minecraft.client.font.FontStorage;
import net.minecraft.client.font.TextRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TextRenderer.class)
public interface TextRendererAccessor {
  @Accessor("fontStorage")
  FontStorage lightLevel2025$getFontStorage();
}
