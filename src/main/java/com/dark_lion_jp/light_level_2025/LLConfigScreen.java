package com.dark_lion_jp.light_level_2025;

import java.io.IOException;
import java.nio.file.FileSystemException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Settings screen for every field of the YAML config, built from vanilla widgets only. Mod Menu
 * opens it through {@link ModMenuIntegration}. Input is validated while typing; Save writes the
 * file first and applies the new settings only when the write succeeded.
 */
public class LLConfigScreen extends Screen {

  private static final Logger LOGGER = LoggerFactory.getLogger("light-level-2025");
  private static final String KEY = "light_level_2025.config.";

  private static final int LABEL_WIDTH = 150;
  private static final int INPUT_WIDTH = 160;
  private static final int SPACING = 8;
  private static final int ROW_WIDTH = LABEL_WIDTH + SPACING + INPUT_WIDTH;
  private static final int SWATCH_SIZE = 20;
  private static final int LIST_HEIGHT = 66;
  private static final int BUTTON_WIDTH = 100;
  private static final int FOOTER_HEIGHT = 60;

  private static final int TEXT_COLOR = 0xFFE0E0E0;
  private static final int ERROR_COLOR = 0xFFFF5555;
  private static final int NOTICE_COLOR = 0xFFFFFF55;

  private static final Pattern INTEGER = Pattern.compile("[-+]?\\d{1,9}");
  private static final Pattern DECIMAL =
      Pattern.compile("[-+]?(\\d{1,9}(\\.\\d*)?|\\.\\d+)([eE][-+]?\\d{1,2})?");
  private static final Pattern COLOR = Pattern.compile("#?[0-9A-Fa-f]{6}");

  private final Screen parent;
  private final Config original;
  private final HeaderAndFooterLayout layout;
  private final List<Field<?>> fields = new ArrayList<>();
  private ScrollableLayout scrollArea;
  private CycleButton<Boolean> hideSafeButton;
  private boolean hideSafe;
  private StatusLine status;
  private Button saveButton;
  private Component saveError;

  public LLConfigScreen(Screen parent) {
    super(Component.translatable(KEY + "title"));
    this.parent = parent;
    Config current = LightLevel2025.getConfig();
    this.original = current != null ? current : new Config();
    this.layout = new HeaderAndFooterLayout(this,
        HeaderAndFooterLayout.DEFAULT_HEADER_AND_FOOTER_HEIGHT, FOOTER_HEIGHT);
  }

  @Override
  protected void init() {
    layout.addTitleHeader(title, font);

    LinearLayout content = LinearLayout.vertical().spacing(4);
    content.defaultCellSetting().alignHorizontallyLeft();
    section(content, "render_distance");
    integerField(content, "render_distance.horizontal", 0, 128,
        c -> c.render_distance.horizontal, (c, v) -> c.render_distance.horizontal = v);
    integerField(content, "render_distance.vertical", 0, 128,
        c -> c.render_distance.vertical, (c, v) -> c.render_distance.vertical = v);

    section(content, "block");
    blockListField(content, "block.blacklist",
        c -> c.block.blacklist, (c, v) -> c.block.blacklist = v);
    blockListField(content, "block.whitelist",
        c -> c.block.whitelist, (c, v) -> c.block.whitelist = v);

    section(content, "text");
    colorField(content, "text.color.safe",
        c -> c.text.color.safe, (c, v) -> c.text.color.safe = v);
    colorField(content, "text.color.warning",
        c -> c.text.color.warning, (c, v) -> c.text.color.warning = v);
    colorField(content, "text.color.danger",
        c -> c.text.color.danger, (c, v) -> c.text.color.danger = v);
    colorField(content, "text.color.neutral",
        c -> c.text.color.neutral, (c, v) -> c.text.color.neutral = v);
    decimalField(content, "text.scale.normal", 0.001f, 1f,
        c -> c.text.scale.normal, (c, v) -> c.text.scale.normal = v);
    decimalField(content, "text.scale.debug", 0.001f, 1f,
        c -> c.text.scale.debug, (c, v) -> c.text.scale.debug = v);
    decimalField(content, "text.offset_y_base", -4f, 4f,
        c -> c.text.offset_y_base, (c, v) -> c.text.offset_y_base = v);
    hideSafe = original.text.hide_safe;
    hideSafeButton = CycleButton.onOffBuilder(hideSafe)
        .displayOnlyValue()
        .withTooltip(value -> Tooltip.create(Component.translatable(KEY + "text.hide_safe.tooltip")))
        .create(0, 0, INPUT_WIDTH, 20, label("text.hide_safe"), (button, value) -> {
          hideSafe = value;
          onEdited();
        });
    row(content, "text.hide_safe", hideSafeButton);

    section(content, "cache");
    integerField(content, "cache.update_interval_frames", 1, 1200,
        c -> c.cache.update_interval_frames, (c, v) -> c.cache.update_interval_frames = v);

    // In 26.1.2 the scroll container collects its child widgets at construction.
    scrollArea = layout.addToContents(
        new ScrollableLayout(minecraft, content, layout.getContentHeight()));

    LinearLayout footer = layout.addToFooter(LinearLayout.vertical().spacing(6));
    footer.defaultCellSetting().alignHorizontallyCenter();
    status = footer.addChild(new StatusLine(font, Math.max(ROW_WIDTH, Math.min(460, width - 20))));
    LinearLayout buttons = footer.addChild(LinearLayout.horizontal().spacing(SPACING));
    buttons.addChild(Button.builder(Component.translatable(KEY + "reset"), b -> resetToDefaults())
        .width(BUTTON_WIDTH)
        .tooltip(Tooltip.create(Component.translatable(KEY + "reset.tooltip")))
        .build());
    buttons.addChild(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
        .width(BUTTON_WIDTH)
        .build());
    saveButton = buttons.addChild(Button.builder(Component.translatable(KEY + "save"), b -> save())
        .width(BUTTON_WIDTH)
        .build());

    layout.visitWidgets(this::addRenderableWidget);
    updateStatus();
    repositionElements();
  }

  @Override
  protected void repositionElements() {
    scrollArea.arrangeElements();
    scrollArea.setMaxHeight(layout.getContentHeight());
    scrollArea.setMinHeight(layout.getContentHeight());
    layout.arrangeElements();
    scrollArea.setPosition(width / 2 - scrollArea.getWidth() / 2, layout.getHeaderHeight());
  }

  @Override
  public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
      float partialTick) {
    super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    boolean inWorld = minecraft.level != null;
    graphics.blit(RenderPipelines.GUI_TEXTURED, inWorld ? INWORLD_HEADER_SEPARATOR : HEADER_SEPARATOR,
        0, layout.getHeaderHeight() - 2, 0, 0, width, 2, 32, 2);
    graphics.blit(RenderPipelines.GUI_TEXTURED, inWorld ? INWORLD_FOOTER_SEPARATOR : FOOTER_SEPARATOR,
        0, height - layout.getFooterHeight(), 0, 0, width, 2, 32, 2);
  }

  /** Cancel and Escape leave without saving or applying anything. */
  @Override
  public void onClose() {
    minecraft.setScreen(parent);
  }

  private void save() {
    updateStatus();
    if (!saveButton.active) {
      return;
    }
    Config edited = new Config();
    for (Field<?> field : fields) {
      field.applyTo(edited);
    }
    edited.text.hide_safe = hideSafe;
    try {
      edited.save();
    } catch (IOException e) {
      LOGGER.error("Could not save the settings to {}", Config.getPath(), e);
      saveError = Component.translatable(KEY + "save_failed",
          Config.getPath().getFileName().toString(), describe(e));
      updateStatus();
      return;
    }
    LightLevel2025.setConfig(edited);
    minecraft.setScreen(parent);
  }

  /** A short reason for the status line; the log has the full stack trace. */
  private static String describe(IOException e) {
    String reason = e.getClass().getSimpleName();
    if (e instanceof FileSystemException fileError) {
      String detail = fileError.getReason();
      if (detail == null && fileError.getFile() != null) {
        detail = Path.of(fileError.getFile()).getFileName().toString();
      }
      return detail == null ? reason : reason + ": " + detail;
    }
    return e.getMessage() == null ? reason : reason + ": " + e.getMessage();
  }

  /** Fills every input with the default values. Nothing is saved until Save is pressed. */
  private void resetToDefaults() {
    Config defaults = new Config();
    for (Field<?> field : fields) {
      field.show(defaults);
    }
    hideSafe = defaults.text.hide_safe;
    hideSafeButton.setValue(hideSafe);
    onEdited();
  }

  private void onEdited() {
    saveError = null;
    updateStatus();
  }

  private void updateStatus() {
    List<Component> problems = new ArrayList<>();
    for (Field<?> field : fields) {
      if (field.error() != null) {
        problems.add(Component.empty().append(field.label).append(": ").append(field.error()));
      }
    }
    if (saveButton != null) {
      saveButton.active = problems.isEmpty();
    }
    if (status == null) {
      return;
    }
    if (saveError != null) {
      status.show(saveError, ERROR_COLOR);
    } else if (!problems.isEmpty()) {
      Component message = problems.getFirst();
      if (problems.size() > 1) {
        message = Component.empty().append(message).append(" ")
            .append(Component.translatable(KEY + "more_problems", problems.size() - 1));
      }
      status.show(message, ERROR_COLOR);
    } else if (Config.isFileUnreadable()) {
      status.show(Component.translatable(KEY + "file_unreadable"), NOTICE_COLOR);
    } else {
      status.show(Component.empty(), TEXT_COLOR);
    }
  }

  // ------------------------------------------------------------------ rows --

  private static Component label(String key) {
    return Component.translatable(KEY + key);
  }

  private void section(LinearLayout content, String key) {
    content.addChild(new StringWidget(ROW_WIDTH, 16,
            Component.translatable(KEY + "section." + key).withStyle(ChatFormatting.BOLD), font),
        settings -> settings.paddingTop(6));
  }

  private void row(LinearLayout content, String key, AbstractWidget... inputs) {
    LinearLayout row = content.addChild(LinearLayout.horizontal().spacing(SPACING));
    row.defaultCellSetting().alignVerticallyMiddle();
    // Fixed width keeps the inputs in one column; longer labels are clipped.
    row.addChild(new StringWidget(LABEL_WIDTH, 20, label(key), font));
    for (AbstractWidget input : inputs) {
      row.addChild(input);
    }
  }

  private EditBox editBox(String key, int width, Component hint) {
    EditBox box = new EditBox(font, width, 20, label(key));
    box.setMaxLength(64);
    box.setHint(hint.copy().withStyle(ChatFormatting.DARK_GRAY));
    return box;
  }

  private static Component range(Object min, Object max) {
    return Component.translatable(KEY + "range", String.valueOf(min), String.valueOf(max));
  }

  private void integerField(LinearLayout content, String key, int min, int max,
      Function<Config, Integer> getter, BiConsumer<Config, Integer> setter) {
    EditBox box = editBox(key, INPUT_WIDTH, range(min, max));
    addField(new Field<>(key, getter, setter, String::valueOf, text -> {
      String trimmed = text.trim();
      if (INTEGER.matcher(trimmed).matches()) {
        int value = Integer.parseInt(trimmed);
        if (value >= min && value <= max) {
          return Result.ok(value);
        }
      }
      return Result.error(Component.translatable(KEY + "error.integer", min, max));
    }, box));
    row(content, key, box);
  }

  private void decimalField(LinearLayout content, String key, float min, float max,
      Function<Config, Float> getter, BiConsumer<Config, Float> setter) {
    EditBox box = editBox(key, INPUT_WIDTH, range(min, max));
    addField(new Field<>(key, getter, setter, String::valueOf, text -> {
      String trimmed = text.trim();
      if (DECIMAL.matcher(trimmed).matches()) {
        float value = Float.parseFloat(trimmed);
        if (Float.isFinite(value) && value >= min && value <= max) {
          return Result.ok(value);
        }
      }
      return Result.error(Component.translatable(KEY + "error.decimal", String.valueOf(min),
          String.valueOf(max)));
    }, box));
    row(content, key, box);
  }

  private void colorField(LinearLayout content, String key,
      Function<Config, Config.Hex> getter, BiConsumer<Config, Config.Hex> setter) {
    EditBox box = editBox(key, INPUT_WIDTH - SPACING - SWATCH_SIZE, Component.literal("RRGGBB"));
    ColorSwatch swatch = new ColorSwatch();
    Field<Config.Hex> field = new Field<>(key, getter, setter,
        hex -> String.format("%06X", hex.value & 0x00FFFFFF), text -> {
      String trimmed = text.trim();
      if (COLOR.matcher(trimmed).matches()) {
        String digits = trimmed.startsWith("#") ? trimmed.substring(1) : trimmed;
        // The YAML reader always stores colors as opaque ARGB.
        return Result.ok(new Config.Hex(0xFF000000 | Integer.parseInt(digits, 16)));
      }
      return Result.error(Component.translatable(KEY + "error.color"));
    }, box);
    field.onValidated = hex -> swatch.color = hex != null ? hex.value : null;
    addField(field);
    row(content, key, box, swatch);
  }

  private void blockListField(LinearLayout content, String key,
      Function<Config, Set<String>> getter, BiConsumer<Config, Set<String>> setter) {
    Set<String> previous = getter.apply(original);
    StringWidget listLabel = new StringWidget(ROW_WIDTH, 12, label(key), font);
    MultiLineEditBox box = MultiLineEditBox.builder()
        .setPlaceholder(Component.translatable(KEY + "block.placeholder")
            .withStyle(ChatFormatting.DARK_GRAY))
        .setTextColor(TEXT_COLOR)
        .build(font, ROW_WIDTH, LIST_HEIGHT, label(key));
    addField(new Field<>(key, getter, setter, ids ->
        String.join("\n", ids.stream().map(id -> id == null ? " " : id).toList()),
        text -> parseBlockList(text, previous),
        box, box::getValue, value -> {
          box.setValue(value);
          box.setScrollAmount(0); // show the list from its first entry
        }, color -> listLabel.setMessage(label(key).copy().withColor(color)), box::setValueListener));
    content.addChild(listLabel);
    content.addChild(box);
  }

  /**
   * One block ID per line; blank lines are ignored. New IDs must name a registered block. IDs that
   * were already saved are kept as written, so entries for blocks of a mod that is not loaded right
   * now survive a save.
   */
  private static Result<Set<String>> parseBlockList(String text, Set<String> previous) {
    Set<String> ids = new LinkedHashSet<>();
    String[] lines = text.split("\n", -1);
    for (int i = 0; i < lines.length; i++) {
      String trimmed = lines[i].trim();
      if (trimmed.isEmpty()) {
        // Keep an existing empty YAML entry, but let clearing the field remove it.
        if (!lines[i].isEmpty() && previous.contains(null)) {
          ids.add(null);
        }
        continue;
      }
      if (previous.contains(trimmed)) {
        ids.add(trimmed);
        continue;
      }
      Identifier id = Identifier.tryParse(trimmed);
      if (id == null) {
        return Result.error(Component.translatable(KEY + "error.block_id", i + 1, trimmed));
      }
      if (BuiltInRegistries.BLOCK.containsKey(id)) {
        ids.add(id.toString());
      } else {
        return Result.error(Component.translatable(KEY + "error.unknown_block", i + 1, trimmed));
      }
    }
    return Result.ok(ids);
  }

  private <T> void addField(Field<T> field) {
    fields.add(field);
    field.show(original);
  }

  // -------------------------------------------------------------- helpers --

  private record Result<T>(T value, Component error) {

    static <T> Result<T> ok(T value) {
      return new Result<>(value, null);
    }

    static <T> Result<T> error(Component error) {
      return new Result<>(null, error);
    }
  }

  /** One config value: its widget, how to show it, and how to parse it back. */
  private final class Field<T> {

    private final Component label;
    private final Function<Config, T> getter;
    private final BiConsumer<Config, T> setter;
    private final Function<T, String> formatter;
    private final Function<String, Result<T>> parser;
    private final AbstractWidget widget;
    private final Supplier<String> text;
    private final Consumer<String> setText;
    private final IntConsumer setTextColor;
    private final Tooltip hint;
    private Consumer<T> onValidated = value -> {
    };
    private Result<T> result;

    Field(String key, Function<Config, T> getter, BiConsumer<Config, T> setter,
        Function<T, String> formatter, Function<String, Result<T>> parser, EditBox box) {
      this(key, getter, setter, formatter, parser, box, box::getValue, box::setValue,
          box::setTextColor, box::setResponder);
    }

    Field(String key, Function<Config, T> getter, BiConsumer<Config, T> setter,
        Function<T, String> formatter, Function<String, Result<T>> parser, AbstractWidget widget,
        Supplier<String> text, Consumer<String> setText, IntConsumer setTextColor,
        Consumer<Consumer<String>> listen) {
      this.label = label(key);
      this.getter = getter;
      this.setter = setter;
      this.formatter = formatter;
      this.parser = parser;
      this.widget = widget;
      this.text = text;
      this.setText = setText;
      this.setTextColor = setTextColor;
      this.hint = Tooltip.create(Component.translatable(KEY + key + ".tooltip"));
      listen.accept(value -> {
        validate();
        onEdited();
      });
    }

    void show(Config config) {
      setText.accept(formatter.apply(getter.apply(config)));
      validate();
    }

    void validate() {
      result = parser.apply(text.get());
      boolean valid = result.error() == null;
      setTextColor.accept(valid ? TEXT_COLOR : ERROR_COLOR);
      widget.setTooltip(valid ? hint : Tooltip.create(result.error()));
      onValidated.accept(result.value());
    }

    Component error() {
      return result == null ? null : result.error();
    }

    void applyTo(Config config) {
      setter.accept(config, result.value());
    }
  }

  /** A filled square showing the color typed next to it, or a cross while the input is invalid. */
  private static final class ColorSwatch extends AbstractWidget {

    private Integer color;

    ColorSwatch() {
      super(0, 0, SWATCH_SIZE, SWATCH_SIZE, Component.empty());
      active = false;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
        float partialTick) {
      int x = getX();
      int y = getY();
      int right = x + getWidth();
      int bottom = y + getHeight();
      graphics.fill(x, y, right, bottom, 0xFFA0A0A0);
      graphics.fill(x + 1, y + 1, right - 1, bottom - 1, 0xFF000000);
      if (color != null) {
        graphics.fill(x + 2, y + 2, right - 2, bottom - 2, color);
      } else {
        for (int i = 3; i < getWidth() - 3; i++) {
          graphics.fill(x + i, y + i, x + i + 1, y + i + 1, ERROR_COLOR);
          graphics.fill(right - i - 1, y + i, right - i, y + i + 1, ERROR_COLOR);
        }
      }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
    }
  }

  /** Up to two centered lines for validation problems, save failures and notices. */
  private static final class StatusLine extends AbstractWidget {

    private final Font font;
    private int color = TEXT_COLOR;

    StatusLine(Font font, int width) {
      super(0, 0, width, 2 * font.lineHeight + 2, Component.empty());
      this.font = font;
      active = false;
    }

    void show(Component message, int color) {
      setMessage(message);
      this.color = color;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
        float partialTick) {
      List<FormattedCharSequence> lines = font.split(getMessage(), getWidth());
      for (int i = 0; i < Math.min(2, lines.size()); i++) {
        graphics.centeredText(font, lines.get(i), getX() + getWidth() / 2,
            getY() + i * (font.lineHeight + 2), color);
      }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
      output.add(NarratedElementType.TITLE, getMessage());
    }
  }
}
