package com.dark_lion_jp.light_level_2025;

import com.esotericsoftware.yamlbeans.YamlConfig.WriteClassName;
import com.esotericsoftware.yamlbeans.scalar.ScalarSerializer;
import com.esotericsoftware.yamlbeans.YamlConfig;
import com.esotericsoftware.yamlbeans.YamlReader;
import com.esotericsoftware.yamlbeans.YamlWriter;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.block.Block;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

public class Config {

  public int version = BuildConfig.CONFIG_VERSION;

  public render_distance render_distance = new render_distance();

  public block block = new block();

  public text text = new text();

  public cache cache = new cache();

  public static class render_distance {

    public int horizontal = 16;
    public int vertical = 4;
  }

  public static class block {

    public Set<String> blacklist = new LinkedHashSet<>();
    public Set<String> whitelist = new LinkedHashSet<>();
  }

  public static class text {

    public color color = new color();
    public scale scale = new scale();
    public float offset_y_base = 0.1f;
    public boolean hide_safe = false;

    public static class color {

      public Hex safe = new Hex(0xFF40FF40);
      public Hex warning = new Hex(0xFFFFFF40);
      public Hex danger = new Hex(0xFFFF4040);
      public Hex neutral = new Hex(0xFFFFFFFF);
    }

    public static class scale {

      public float normal = 1f / 32f;
      public float debug = 1f / 48f;
    }
  }

  public static class cache {

    public int update_interval_frames = 20;
  }

  public static class Hex {

    public int value;

    public Hex(int value) {
      this.value = value;
    }
  }

  private static class HexColorSerializer implements ScalarSerializer<Hex> {

    @Override
    public String write(Hex hex) {
      return String.format("%06X", hex.value & 0x00FFFFFF);
    }

    @Override
    public Hex read(String value) {
      return new Hex(
          0xFF000000 | Integer.parseInt(value, 16)
      );
    }
  }

  private static final Logger LOGGER = LogManager.getLogger("light-level-2025");

  private static final Path path = FabricLoader
      .getInstance()
      .getConfigDir()
      .resolve(BuildConfig.CONFIG_PATH);

  // Static, so YamlBeans never writes it to the config file.
  private static boolean fileUnreadable = false;

  /**
   * Whether the last {@link #load()} found a config file it could not read and fell back to the
   * defaults. Saving then replaces that file.
   */
  public static boolean isFileUnreadable() {
    return fileUnreadable;
  }

  public static Path getPath() {
    return path;
  }

  private transient Set<Block> blockBlacklist = Collections.emptySet();
  private transient Set<Block> blockWhitelist = Collections.emptySet();

  public Set<Block> getBlockBlacklist() {
    return blockBlacklist;
  }

  public Set<Block> getBlockWhitelist() {
    return blockWhitelist;
  }

  private void resolveBlocks() {
    Set<String> ignored = new LinkedHashSet<>();
    blockBlacklist = resolve(block.blacklist, ignored);
    blockWhitelist = resolve(block.whitelist, ignored);
    if (!ignored.isEmpty()) {
      LOGGER.warn("Ignoring malformed or unknown block IDs in {}: {}", path, ignored);
    }
  }

  private static Set<Block> resolve(Set<String> ids, Set<String> ignored) {
    Set<Block> blocks = new LinkedHashSet<>();
    for (String value : ids) {
      Identifier id = value == null ? null : Identifier.ofNullable(value);
      if (id == null || !Registry.BLOCK.containsId(id)) {
        ignored.add(value);
        continue;
      }
      blocks.add(Registry.BLOCK.get(id));
    }
    return blocks;
  }

  public Config load() {
    File configFile = new File(String.valueOf(path));

    if (!configFile.exists()) {
      fileUnreadable = false;
      Config config = new Config();
      config.saveAtStartup();
      return config;
    }
    try (FileReader reader = new FileReader(configFile)) {
      YamlConfig yamlConfig = new YamlConfig();
      yamlConfig.setScalarSerializer(Hex.class, new HexColorSerializer());
      // Keep the block lists in file order (YamlBeans would otherwise read them into a HashSet).
      yamlConfig.setPropertyDefaultType(block.class, "blacklist", LinkedHashSet.class);
      yamlConfig.setPropertyDefaultType(block.class, "whitelist", LinkedHashSet.class);

      YamlReader yamlReader = new YamlReader(reader, yamlConfig);
      Config config = yamlReader.read(Config.class);
      yamlReader.close();
      fileUnreadable = false;

      if (config.version != BuildConfig.CONFIG_VERSION) {
        config.upgrade();
        config.saveAtStartup();
      } else {
        config.resolveBlocks();
      }

      return config;
    } catch (IOException e) {
      LOGGER.warn("Could not read {}; using the default settings for this session", path, e);
      fileUnreadable = true;
      return new Config();
    }
  }

  /**
   * Writes this config to the config file. The file is replaced only after the whole document has
   * been written, so a failed save leaves the previous file intact.
   *
   * @throws IOException if the config could not be serialized or written.
   */
  public void save() throws IOException {
    resolveBlocks();
    YamlConfig yamlConfig = new YamlConfig();
    yamlConfig.writeConfig.setVersion(null);
    yamlConfig.writeConfig.setExplicitFirstDocument(false);
    yamlConfig.writeConfig.setWriteRootTags(false);
    yamlConfig.writeConfig.setWriteDefaultValues(true);
    yamlConfig.writeConfig.setWriteClassname(WriteClassName.NEVER);
    yamlConfig.writeConfig.setKeepBeanPropertyOrder(true);
    yamlConfig.setScalarSerializer(Hex.class, new HexColorSerializer());

    StringWriter buffer = new StringWriter();
    YamlWriter yamlWriter = new YamlWriter(buffer, yamlConfig);
    yamlWriter.write(this);
    yamlWriter.close();

    // Replace the file a symbolic link points to, not the link itself.
    Path target = Files.isSymbolicLink(path) ? path.toRealPath() : path;
    Path temporary = target.resolveSibling(target.getFileName() + ".tmp");
    try {
      Files.write(temporary, buffer.toString().getBytes(StandardCharsets.UTF_8));
      try {
        Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING,
            StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException e) {
        Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
      }
    } catch (IOException e) {
      try {
        Files.deleteIfExists(temporary);
      } catch (IOException cleanupError) {
        e.addSuppressed(cleanupError);
      }
      throw e;
    }
    fileUnreadable = false;
  }

  /** Startup saves stay best-effort: the game starts with these settings even if writing fails. */
  private void saveAtStartup() {
    try {
      save();
    } catch (IOException e) {
      LOGGER.warn("Could not write {}", path, e);
    }
  }

  public void upgrade() {
    if (this.version < 4) {
      Arrays.asList(
          "minecraft:air",
          "minecraft:barrier",
          "minecraft:bedrock",
          "minecraft:chain_command_block",
          "minecraft:command_block",
          "minecraft:end_portal",
          "minecraft:nether_portal",
          "minecraft:repeating_command_block"
      ).forEach(block.blacklist::remove);
      Arrays.asList(
          "minecraft:mud",
          "minecraft:slime_block",
          "minecraft:soul_sand"
      ).forEach(block.whitelist::remove);
    }

    this.version = BuildConfig.CONFIG_VERSION;
  }
}
