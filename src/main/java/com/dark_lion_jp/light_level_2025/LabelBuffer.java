package com.dark_lion_jp.light_level_2025;

import com.dark_lion_jp.light_level_2025.mixin.TextRendererAccessor;
import net.minecraft.client.font.FontStorage;
import net.minecraft.client.font.GlyphRenderer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.opengl.GL11;

/** Draw camera-facing glyphs in one buffer, flushing only when the font atlas changes. */
final class LabelBuffer extends BufferBuilder {
  private final BufferRenderer renderer = new BufferRenderer();
  private Identifier atlas;
  private Vec3d eye;
  private double sinYaw, cosYaw, sinPitch, cosPitch;
  private double x, y, z, scale, depth;

  LabelBuffer() {
    super(16384);
  }

  void setCamera(Camera camera) {
    eye = camera.getPos();
    double yaw = Math.toRadians(-camera.getYaw() - 180);
    double pitch = Math.toRadians(-camera.getPitch());
    sinYaw = Math.sin(yaw);
    cosYaw = Math.cos(yaw);
    sinPitch = Math.sin(pitch);
    cosPitch = Math.cos(pitch);
  }

  @Override
  public BufferBuilder vertex(double u, double v, double w) {
    // Undo Camera.update's rotations in reverse order, with positive Z toward the viewer.
    double up = -v * scale;
    double forward = (w + depth) * scale;
    double dz = up * sinPitch + forward * cosPitch;
    return super.vertex(x + u * scale * cosYaw + dz * sinYaw,
        y + up * cosPitch - forward * sinPitch, z - u * scale * sinYaw + dz * cosYaw);
  }

  void label(TextRenderer font, TextureManager textures, BlockPos pos, float offset,
      float textScale, String text, int color) {
    x = pos.getX() + 0.5 - eye.x;
    y = pos.getY() + offset - eye.y;
    z = pos.getZ() + 0.5 - eye.z;
    scale = textScale;
    float left = -font.getStringWidth(text) / 2.0f;
    float top = -font.fontHeight / 2.0f;
    if (font.isRightToLeft()) {
      text = font.mirror(text);
    }
    FontStorage storage = ((TextRendererAccessor) font).lightLevel2025$getFontStorage();
    depth = 0;
    layer(storage, textures, text, left + 1, top + 1, (color & 0xFCFCFC) >>> 2);
    depth = 0.03f;
    layer(storage, textures, text, left, top, color);
  }

  private void layer(FontStorage storage, TextureManager textures, String text,
      float left, float top, int color) {
    for (int i = 0; i < text.length(); i++) {
      char ch = text.charAt(i);
      GlyphRenderer glyph = storage.getGlyphRenderer(ch);
      Identifier id = glyph.getId();
      if (id != null) {
        if (!id.equals(atlas)) {
          flush(textures);
          begin(GL11.GL_QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
          atlas = id;
        }
        glyph.draw(textures, false, left, top, this, ((color >> 16) & 255) / 255f,
            ((color >> 8) & 255) / 255f, (color & 255) / 255f, 1);
      }
      left += storage.getGlyph(ch).getAdvance();
    }
  }

  void flush(TextureManager textures) {
    if (atlas != null) {
      end();
      textures.bindTexture(atlas);
      renderer.draw(this);
      atlas = null;
    }
  }
}
