package com.dark_lion_jp.light_level_2025;

import com.mojang.blaze3d.platform.GlStateManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VisibleRegion;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.world.dimension.DimensionType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BoundingBox;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.LightType;
import net.minecraft.world.RayTraceContext;
import net.minecraft.world.SpawnHelper;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

public class LLWorldRenderer {

  private static Config config;

  private static final List<BlockCached> blocksCached = new ArrayList<>();
  private static final LabelBuffer labels = new LabelBuffer();
  private static final int SAFE_LIGHT = 8;
  private static final int NETHER_SAFE_LIGHT = 12;
  private static int frameCounter = 0;

  /**
   * Represents a cached block with its light level text properties.
   */
  private static class BlockCached {

    public final BlockPos position;
    public final String text;
    public final float textScale;
    public final int textColor;
    public final float textOffsetY;

    public BlockCached(BlockPos position, String text, float textScale, int textColor,
        float textYOffset) {
      this.position = position.toImmutable();
      this.text = text;
      this.textScale = textScale;
      this.textColor = textColor;
      this.textOffsetY = textYOffset;
    }
  }

  /**
   * Determines the color of the light level text based on block and sky light levels, considering
   * the current dimension.
   *
   * @param world           The current game world.
   * @param blockLightLevel The block light level at the position.
   * @param skyLightLevel   The sky light level at the position.
   * @return The color code for the text in AARRGGBB format.
   */
  private static int getTextColor(World world, int blockLightLevel, int skyLightLevel) {
    Config.Hex textColorHex;
    DimensionType currentDimension = world.getDimension().getType();
    if (currentDimension.equals(DimensionType.OVERWORLD)) {
      if (blockLightLevel >= SAFE_LIGHT) {
        textColorHex = config.text.color.safe;
      } else if (skyLightLevel >= SAFE_LIGHT) {
        textColorHex = config.text.color.warning;
      } else {
        textColorHex = config.text.color.danger;
      }
    } else if (currentDimension.equals(DimensionType.THE_NETHER)) {
      if (blockLightLevel >= NETHER_SAFE_LIGHT) {
        textColorHex = config.text.color.safe;
      } else {
        textColorHex = config.text.color.danger;
      }
    } else if (currentDimension.equals(DimensionType.THE_END)) {
      if (blockLightLevel >= SAFE_LIGHT) {
        textColorHex = config.text.color.safe;
      } else {
        textColorHex = config.text.color.danger;
      }
    } else {
      textColorHex = config.text.color.neutral;
    }

    return textColorHex.value;
  }

  /**
   * Calculates the necessary Y offset for the text to prevent it from visually overlapping with the
   * block it's drawn above.
   *
   * @param blockBoundingBoxDrawAt The optional bounding box of the block below the text.
   * @param textWidthScaled        The scaled width of the text.
   * @param textHeightScaled       The scaled height of the text.
   * @return The Y offset to apply to the text position.
   */
  private static float getTextOffsetY(Optional<BoundingBox> blockBoundingBoxDrawAt,
      float textWidthScaled,
      float textHeightScaled) {
    float textOffsetY = config.text.offset_y_base;

    // If the block has a visual shape, check for potential XZ-axis overlap at any rotation.
    if (blockBoundingBoxDrawAt.isPresent()) {
      float textMaxLength = (float) Math.hypot(textWidthScaled, textHeightScaled);
      boolean textOverlapped = blockBoundingBoxDrawAt.get().intersects(
          0.5f - textMaxLength / 2f,
          0,
          0.5f - textMaxLength / 2f,
          0.5f + textMaxLength / 2f,
          textHeightScaled,
          0.5f + textMaxLength / 2f
      );
      if (textOverlapped) {
        // If overlap occurs, move text up by the block's height.
        textOffsetY += (float) blockBoundingBoxDrawAt.get().getYSize();
      }
    }
    return textOffsetY;
  }

  /**
   * Determines if a given position's light level is "safe" for mob spawning, considering the
   * specific dimension.
   *
   * @param world           The current game world.
   * @param blockLightLevel The block light level at the position.
   * @return True if the light level is considered safe, false otherwise.
   */
  private static boolean isLightLevelSafe(World world, int blockLightLevel) {
    // Retrieve the current dimension's identifier
    DimensionType currentDimension = world.getDimension().getType();

    // Check safety rules based on the dimension
    if (currentDimension.equals(DimensionType.OVERWORLD)) {
      // In Overworld, light level >= 8 is safe
      return blockLightLevel >= SAFE_LIGHT;
    } else if (currentDimension.equals(DimensionType.THE_NETHER)) {
      // In Nether, light level > 11 is safe
      return blockLightLevel >= NETHER_SAFE_LIGHT;
    } else if (currentDimension.equals(DimensionType.THE_END)) {
      // In The End, light level >= 8 is safe
      return blockLightLevel >= SAFE_LIGHT;
    } else {
      // For any other dimension, assume unsafe
      return false;
    }
  }

  public static void requestRefresh() {
    frameCounter = LightLevel2025.getConfig().cache.update_interval_frames - 1;
  }

  /**
   * Renders the light levels around the player. This is the main rendering entry point.
   */
  public static void render(Camera camera, VisibleRegion frameFrustum) {
    if (!LightLevel2025.isEnabled()) {
      return;
    }

    MinecraftClient client = MinecraftClient.getInstance();
    if (client == null || client.player == null || client.world == null
        || client.textRenderer == null) {
      return;
    }

    config = LightLevel2025.getConfig();
    World world = client.world;
    Optional<VisibleRegion> frustum = Optional.ofNullable(frameFrustum);
    TextRenderer gameTextRenderer = client.textRenderer;
    PlayerEntity player = client.player;
    BlockPos playerPosition = player.getBlockPos();
    Vec3d cameraPosition = camera.getPos();

    frameCounter++;
    // Update cached render targets at a configured interval.
    if (frameCounter >= config.cache.update_interval_frames) {
      boolean shouldShowBothValues = client.options.debugEnabled;
      updateRenderTargets(world, player, frustum, gameTextRenderer, playerPosition, cameraPosition,
          shouldShowBothValues);
      frameCounter = 0;
    }

    if (blocksCached.isEmpty()) {
      return;
    }
    // Restore the atlas binding through GlStateManager so its cache stays synchronized.
    // Keep other state changes local to the fixed-function attribute stacks.
    int active = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
    GlStateManager.activeTexture(GL13.GL_TEXTURE0);
    int texture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
    GL11.glPushClientAttrib(GL11.GL_CLIENT_VERTEX_ARRAY_BIT);
    GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT
        | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
    try {
      GL13.glActiveTexture(GL13.GL_TEXTURE1);
      GL11.glDisable(GL11.GL_TEXTURE_2D);
      GL13.glActiveTexture(GL13.GL_TEXTURE0);
      GL11.glEnable(GL11.GL_TEXTURE_2D);
      GL11.glDisable(GL11.GL_LIGHTING);
      GL11.glDisable(GL11.GL_FOG);
      GL11.glDisable(GL11.GL_CULL_FACE);
      GL11.glEnable(GL11.GL_DEPTH_TEST);
      GL11.glDepthMask(true);
      GL11.glEnable(GL11.GL_BLEND);
      GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
      GL11.glEnable(GL11.GL_ALPHA_TEST);
      GL11.glAlphaFunc(GL11.GL_GREATER, 0.1f);
      TextureManager textures = client.getTextureManager();
      labels.setCamera(camera);
      for (BlockCached target : blocksCached) {
        labels.label(gameTextRenderer, textures, target.position,
            target.textOffsetY, target.textScale, target.text, target.textColor);
      }
      labels.flush(textures);
    } finally {
      GlStateManager.bindTexture(texture);
      GL11.glPopAttrib();
      GL11.glPopClientAttrib();
      GlStateManager.activeTexture(active);
    }
  }

  /**
   * Checks if the light level information should be rendered at a given position. This involves
   * checks for block properties, frustum visibility, and line-of-sight.
   *
   * @param world             The current game world.
   * @param player            The player entity, used for raycasting (to ignore self).
   * @param frustum           The optional frustum for camera visibility checking.
   * @param cameraPosition    The current position of the camera.
   * @param positionToCheck   The block position to check for rendering.
   * @param blockStateToCheck The block state at the position to check.
   * @param mob               The mob used for spawn checks in this dimension.
   * @return True if the light level should be rendered, false otherwise.
   */
  private static boolean shouldRenderLightLevel(World world, PlayerEntity player,
      Optional<VisibleRegion> frustum, Vec3d cameraPosition, BlockPos positionToCheck,
      BlockState blockStateToCheck, EntityType<?> mob) {
    BlockPos positionBelow = positionToCheck.down();
    BlockState blockStateBelow = world.getBlockState(positionBelow);
    Block blockBelow = blockStateBelow.getBlock();

    // Do not render light levels above blocks in the blacklist.
    if (config.getBlockBlacklist().contains(blockBelow)) {
      return false;
    }

    if (!config.getBlockWhitelist().contains(blockBelow)
        && !blockStateBelow.allowsSpawning(world, positionBelow, mob)) {
      return false;
    }

    if (!blockStateToCheck.getCollisionShape(world, positionToCheck).isEmpty()
        || !SpawnHelper.isClearForSpawn(world, positionToCheck, blockStateToCheck,
            blockStateToCheck.getFluidState())) {
      return false;
    }

    BlockPos head = positionToCheck.up();
    BlockState headState = world.getBlockState(head);
    if (!SpawnHelper.isClearForSpawn(world, head, headState, headState.getFluidState())) {
      return false;
    }

    // Do not render if the block is outside the camera's frustum.
    if (frustum.isPresent() && !frustum.get().intersects(new BoundingBox(positionToCheck))) {
      return false;
    }

    // Perform a raycast from the camera to the target block to check for line-of-sight obstruction.
    RayTraceContext raycastContextOfCenter = new RayTraceContext(
        cameraPosition,
        new Vec3d(positionToCheck).add(0.5, 0.5, 0.5),
        RayTraceContext.ShapeType.COLLIDER,
        RayTraceContext.FluidHandling.NONE,
        player
    );
    RayTraceContext raycastContextOfBottomCenter = new RayTraceContext(
        cameraPosition,
        new Vec3d(positionToCheck).add(0.5, 0, 0.5),
        RayTraceContext.ShapeType.COLLIDER,
        RayTraceContext.FluidHandling.NONE,
        player
    );
    BlockHitResult hitResultOfCenter = world.rayTrace(raycastContextOfCenter);
    BlockHitResult hitResultOfBottomCenter = world.rayTrace(raycastContextOfBottomCenter);
    // If the raycast hits a different block before reaching the target block,
    // and that hit block is opaque, then the view is obstructed.
    if (
        !hitResultOfCenter.getBlockPos().equals(positionToCheck) &&
            world.getBlockState(hitResultOfCenter.getBlockPos()).isFullBoundsCubeForCulling() &&
            !hitResultOfBottomCenter.getBlockPos().equals(positionToCheck) &&
            world.getBlockState(hitResultOfBottomCenter.getBlockPos()).isFullBoundsCubeForCulling()
    ) {
      return false;
    }

    return true;
  }

  private static EntityType<?> spawnMob(World world) {
    if (world.getDimension().getType().equals(DimensionType.THE_NETHER)) {
      return EntityType.MAGMA_CUBE;
    }
    if (world.getDimension().getType().equals(DimensionType.THE_END)) {
      return EntityType.ENDERMAN;
    }
    return EntityType.ZOMBIE;
  }

  /**
   * Updates the list of blocks where light level text should be rendered. This involves iterating
   * through blocks around the player and applying rendering criteria.
   *
   * @param world                The current game world.
   * @param player               The player entity.
   * @param frustum              The camera frustum for visibility checks.
   * @param textRenderer         The text renderer instance.
   * @param playerPosition       The current block position of the player.
   * @param cameraPosition       The current position of the camera.
   * @param shouldShowBothValues True if both block and sky light levels should be displayed (debug
   *                             mode), false otherwise.
   */
  private static void updateRenderTargets(World world, PlayerEntity player,
      Optional<VisibleRegion> frustum,
      TextRenderer textRenderer, BlockPos playerPosition, Vec3d cameraPosition,
      boolean shouldShowBothValues) {
    blocksCached.clear();
    EntityType<?> mob = spawnMob(world);

    BlockPos.Mutable positionToRenderAt = new BlockPos.Mutable();
    int renderRangeHorizontal = config.render_distance.horizontal;
    int renderRangeVertical = config.render_distance.vertical;
    // Max squared distance to limit block iteration to a sphere, slightly extended to cover corners.
    double maxSquaredDistance = renderRangeHorizontal * renderRangeHorizontal * 1.5;

    // Iterate through blocks within the defined rendering range.
    for (int dx = -renderRangeHorizontal; dx <= renderRangeHorizontal; dx++) {
      for (int dz = -renderRangeHorizontal; dz <= renderRangeHorizontal; dz++) {
        for (int dy = -renderRangeVertical; dy <= renderRangeVertical; dy++) {
          positionToRenderAt.set(playerPosition.getX() + dx, playerPosition.getY() + dy,
              playerPosition.getZ() + dz);

          // Skip blocks outside the spherical rendering range.
          if (positionToRenderAt.getSquaredDistance(playerPosition) > maxSquaredDistance) {
            continue;
          }

          // Get block light level and skip rendering if it's safe and the option is enabled.
          int blockLightLevel = world.getLightLevel(LightType.BLOCK, positionToRenderAt);
          if (config.text.hide_safe && isLightLevelSafe(world, blockLightLevel)) {
            continue;
          }

          BlockState blockStateRenderAt = world.getBlockState(positionToRenderAt);
          // Check if the light level should be rendered at this position based on various criteria.
          if (!shouldRenderLightLevel(world, player, frustum, cameraPosition, positionToRenderAt,
              blockStateRenderAt, mob)) {
            continue;
          }

          // Get sky light level and determine text color.
          int skyLightLevel = world.getLightLevel(LightType.SKY, positionToRenderAt);
          int textColor = getTextColor(world, blockLightLevel, skyLightLevel);

          // Get the bounding box of the block at the render position for text offset calculation.
          VoxelShape blockVisualShapeRenderAt = blockStateRenderAt.getOutlineShape(world,
              positionToRenderAt);
          Optional<BoundingBox> blockBoundingBoxRenderAt;
          if (blockVisualShapeRenderAt.isEmpty()) {
            blockBoundingBoxRenderAt = Optional.empty();
          } else {
            blockBoundingBoxRenderAt = Optional.of(blockVisualShapeRenderAt.getBoundingBox());
          }

          // Format the text string and calculate its scale and offset.
          String textToRender;
          if (shouldShowBothValues) {
            textToRender = "■" + blockLightLevel + " ☀" + skyLightLevel;
          } else {
            textToRender = String.valueOf(blockLightLevel);
          }
          float textScale =
              shouldShowBothValues ? config.text.scale.debug : config.text.scale.normal;
          float textWidthScaled = textRenderer.getStringWidth(textToRender) * textScale;
          float textHeightScaled = textRenderer.fontHeight * textScale;
          float textOffsetY = getTextOffsetY(blockBoundingBoxRenderAt,
              textWidthScaled,
              textHeightScaled);

          // Add the block to the cached list for rendering.
          blocksCached.add(
              new BlockCached(positionToRenderAt.toImmutable(), textToRender, textScale, textColor,
                  textOffsetY));
        }
      }
    }
  }
}