package com.dark_lion_jp.light_level_2025;

import com.mojang.blaze3d.systems.RenderSystem;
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
import net.minecraft.util.Formatting;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.SelectionManager;
import net.minecraft.client.gui.ParentElement;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.narration.NarrationPart;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.registry.Registry;
import net.minecraft.client.gui.screen.ScreenTexts;
import net.minecraft.text.LiteralText;
import net.minecraft.text.TranslatableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.text.OrderedText;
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
  private static final int HEADER_HEIGHT = 36;
  private ButtonWidget resetButton;
  private ButtonWidget cancelButton;
  private final List<Field<?>> fields = new ArrayList<>();
  private SettingsList scrollArea;
  private CyclingButtonWidget<Boolean> hideSafeButton;
  private boolean hideSafe;
  private StatusLine status;
  private ButtonWidget saveButton;
  private Text saveError;

  public LLConfigScreen(Screen parent) {
    super(new TranslatableText(KEY + "title"));
    this.parent = parent;
    Config current = LightLevel2025.getConfig();
    this.original = current != null ? current : new Config();
  }

  @Override
  protected void init() {
    if (scrollArea == null) {
      createControls();
    }
    addDrawableChild(scrollArea);
    addDrawableChild(status);
    addDrawableChild(resetButton);
    addDrawableChild(cancelButton);
    addDrawableChild(saveButton);
    updateStatus();
    positionControls();
  }

  private void createControls() {
    SettingsList content = new SettingsList();
    scrollArea = content;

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
    hideSafeButton = CyclingButtonWidget.onOffBuilder(hideSafe)
        .omitKeyText()
        .build(0, 0, INPUT_WIDTH, 20, label("text.hide_safe"), (button, value) -> {
          hideSafe = value;
          onEdited();
        });
    row(content, "text.hide_safe", hideSafeButton);

    section(content, "cache");
    integerField(content, "cache.update_interval_frames", 1, 1200,
        c -> c.cache.update_interval_frames, (c, v) -> c.cache.update_interval_frames = v);

    status = new StatusLine(textRenderer, ROW_WIDTH);
    resetButton = new ButtonWidget(0, 0, BUTTON_WIDTH, 20, new TranslatableText(KEY + "reset"),
        b -> resetToDefaults());
    cancelButton = new ButtonWidget(0, 0, BUTTON_WIDTH, 20, ScreenTexts.CANCEL, b -> onClose());
    saveButton = new ButtonWidget(0, 0, BUTTON_WIDTH, 20, new TranslatableText(KEY + "save"),
        b -> save());
  }

  // Grids in 1.19.3 are widgets themselves. Register only the leaf controls for input.
  // 1.19.2 has no grids, so the list positions its controls directly.
  @Override
  public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
    renderBackground(matrices);
    drawCenteredText(matrices, textRenderer, title, width / 2,
        (HEADER_HEIGHT - textRenderer.fontHeight) / 2, 0xFFFFFFFF);
    super.render(matrices, mouseX, mouseY, delta);
    Text tip = null;
    if (resetButton.isMouseOver(mouseX, mouseY)) {
      tip = new TranslatableText(KEY + "reset.tooltip");
    } else if (scrollArea.isMouseOver(mouseX, mouseY)) {
      if (hideSafeButton.isMouseOver(mouseX, mouseY)) {
        tip = new TranslatableText(KEY + "text.hide_safe.tooltip");
      }
      for (Field<?> field : fields) {
        if (field.widget.isMouseOver(mouseX, mouseY)) {
          tip = field.error() == null ? field.hint : field.error();
          break;
        }
      }
    }
    if (tip != null) {
      renderOrderedTooltip(matrices, textRenderer.wrapLines(tip, 170), mouseX, mouseY);
    }
  }

  private void positionControls() {
    status.setWidth(Math.max(ROW_WIDTH, Math.min(460, width - 20)));
    status.x = (width - status.getWidth()) / 2;
    status.y = height - (FOOTER_HEIGHT + status.getHeight() + 26) / 2;
    resetButton.x = (width - 3 * BUTTON_WIDTH - 2 * SPACING) / 2;
    cancelButton.x = resetButton.x + BUTTON_WIDTH + SPACING;
    saveButton.x = cancelButton.x + BUTTON_WIDTH + SPACING;
    resetButton.y = cancelButton.y = saveButton.y = status.y + status.getHeight() + 6;
    scrollArea.resize(height - HEADER_HEIGHT - FOOTER_HEIGHT);
    scrollArea.x = width / 2 - ROW_WIDTH / 2;
    scrollArea.y = HEADER_HEIGHT;
    scrollArea.scrollbar.refresh();
  }

  // 1.21.5 has no ScrollableLayoutWidget. Move the controls with the layout so mouse
  // coordinates and tooltips follow their visible positions.
  private final class SettingsList extends ClickableWidget implements ParentElement {
    private Element focusedChild;
    private boolean dragging;
    private final List<ClickableWidget> controls = new ArrayList<>();
    private int contentHeight;

    SettingsList() {
      super(0, 0, ROW_WIDTH + 10, 0, new LiteralText(""));
    }

    void add(ClickableWidget... row) {
      int rowHeight = 0;
      for (ClickableWidget control : row) {
        rowHeight = Math.max(rowHeight, control.getHeight());
      }
      int left = 0;
      for (ClickableWidget control : row) {
        controls.add(control);
        int dx = left;
        int dy = contentHeight + (rowHeight - control.getHeight()) / 2;
        positions.add(scroll -> {
          control.x = x + dx;
          control.y = y + dy - scroll;
        });
        left += control.getWidth() + SPACING;
      }
      contentHeight += rowHeight + 4;
    }

    private final List<IntConsumer> positions = new ArrayList<>();

    void resize(int height) {
      this.height = height;
    }

    @Override
    public List<ClickableWidget> children() {
      return controls;
    }

    // ContainerWidget in 1.21.1 only handles child input. Delegate scrolling to vanilla.
    private final Scrollbar scrollbar = new Scrollbar();

    // 1.19 predates ScrollableWidget. Keep the thumb outside the controls.
    private final class Scrollbar extends ClickableWidget {
      private double offset;
      private boolean grabbed;

      Scrollbar() {
        super(0, 0, 8, 0, new LiteralText(""));
      }

      void refresh() {
        x = SettingsList.this.x + ROW_WIDTH + 2;
        y = SettingsList.this.y;
        height = SettingsList.this.getHeight();
        scrollBy(0);
      }

      void scrollBy(double amount) {
        offset = Math.max(0, Math.min(contentHeight - height, offset + amount));
        for (IntConsumer position : positions) {
          position.accept((int) offset);
        }
      }

      private int thumbHeight() {
        return Math.min(height - 1, Math.max(32, height * height / contentHeight));
      }

      @Override
      public void renderButton(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        if (contentHeight > height) {
          int size = thumbHeight();
          int top = y + (int) (offset * (height - size) / (contentHeight - height));
          fill(matrices, x, top, x + width, top + size, 0xFF808080);
          fill(matrices, x, top, x + width - 1, top + size - 1, 0xFFC0C0C0);
        }
      }

      @Override
      public boolean mouseClicked(double x, double y, int button) {
        grabbed = button == 0 && contentHeight > height && isMouseOver(x, y);
        return grabbed;
      }

      @Override
      public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (grabbed) {
          scrollBy(dy * (contentHeight - height) / (height - thumbHeight()));
        }
        return grabbed;
      }

      @Override
      public boolean mouseReleased(double x, double y, int button) {
        grabbed = false;
        return false;
      }

      @Override
      public void appendNarrations(NarrationMessageBuilder output) {}
    }

    @Override
    public boolean mouseScrolled(double x, double y, double vertical) {
      if (ParentElement.super.mouseScrolled(x, y, vertical)) {
        return true;
      }
      scrollbar.scrollBy(-vertical * 20);
      return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
      if (!isMouseOver(x, y)) {
        return false;
      }
      if (scrollbar.mouseClicked(x, y, button)) {
        setFocused(scrollbar);
        return true;
      }
      return ParentElement.super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
      return scrollbar.mouseDragged(x, y, button, dx, dy)
          || ParentElement.super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
      scrollbar.mouseReleased(x, y, button);
      return ParentElement.super.mouseReleased(x, y, button);
    }

    @Override
    public boolean isDragging() {
      return dragging;
    }

    @Override
    public void setDragging(boolean dragging) {
      this.dragging = dragging;
    }

    @Override
    public boolean changeFocus(boolean forward) {
      return ParentElement.super.changeFocus(forward);
    }

    @Override
    public Element getFocused() {
      return focusedChild;
    }

    @Override
    public void setFocused(Element child) {
      focusedChild = child;
      if (child instanceof ClickableWidget widget) {
        int top = widget.y - y;
        int bottom = top + widget.getHeight() - getHeight();
        scrollbar.scrollBy(top < 0 ? top : Math.max(0, bottom));
      }
    }

    @Override
    public void renderButton(MatrixStack matrices, int mouseX, int mouseY, float delta) {
      scrollbar.renderButton(matrices, mouseX, mouseY, delta);
      int bottom = y + getHeight();
      var window = client.getWindow();
      double scale = window.getScaleFactor();
      RenderSystem.enableScissor((int) (x * scale), window.getFramebufferHeight() - (int) (bottom * scale),
          (int) (getWidth() * scale), (int) (getHeight() * scale));
      for (ClickableWidget control : controls) {
        if (control.y + control.getHeight() > y && control.y < bottom) {
          control.render(matrices, mouseX, mouseY, delta);
        }
      }
      RenderSystem.disableScissor();
    }

    @Override
    public void appendNarrations(NarrationMessageBuilder output) {
      if (getFocused() instanceof ClickableWidget widget) {
        widget.appendNarrations(output);
      }
    }
  }

  /** Cancel and Escape leave without saving or applying anything. */
  @Override
  public void onClose() {
    client.openScreen(parent);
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
      saveError = new TranslatableText(KEY + "save_failed",
          Config.getPath().getFileName().toString(), describe(e));
      updateStatus();
      return;
    }
    LightLevel2025.setConfig(edited);
    client.openScreen(parent);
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
    List<Text> problems = new ArrayList<>();
    for (Field<?> field : fields) {
      if (field.error() != null) {
        problems.add(new LiteralText("").append(field.label).append(": ").append(field.error()));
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
      Text message = problems.get(0);
      if (problems.size() > 1) {
        message = new LiteralText("").append(message).append(" ")
            .append(new TranslatableText(KEY + "more_problems", problems.size() - 1));
      }
      status.show(message, ERROR_COLOR);
    } else if (Config.isFileUnreadable()) {
      status.show(new TranslatableText(KEY + "file_unreadable"), NOTICE_COLOR);
    } else {
      status.show(new LiteralText(""), TEXT_COLOR);
    }
  }

  // ------------------------------------------------------------------ rows --

  private static Text label(String key) {
    return new TranslatableText(KEY + key);
  }

  private void section(SettingsList content, String key) {
    content.contentHeight += 6;
    content.add(new TextWidget(ROW_WIDTH, 16,
        new TranslatableText(KEY + "section." + key).formatted(Formatting.BOLD)));
  }

  private void row(SettingsList content, String key, ClickableWidget... inputs) {
    // Fixed width keeps the inputs in one column; longer labels are clipped.
    ClickableWidget[] row = new ClickableWidget[inputs.length + 1];
    row[0] = new TextWidget(LABEL_WIDTH, 20, label(key));
    System.arraycopy(inputs, 0, row, 1, inputs.length);
    content.add(row);
  }

  private final class TextWidget extends ClickableWidget {
    TextWidget(int width, int height, Text text) {
      super(0, 0, width, height, text);
      active = false;
    }

    @Override
    public void renderButton(MatrixStack matrices, int mouseX, int mouseY, float delta) {
      OrderedText line = net.minecraft.util.Language.getInstance()
          .reorder(textRenderer.trimToWidth(getMessage(), width));
      drawCenteredTextWithShadow(matrices, textRenderer, line, x + width / 2,
          y + (height - textRenderer.fontHeight) / 2, 0xFFFFFFFF);
    }

    @Override
    public void appendNarrations(NarrationMessageBuilder output) {
      output.put(NarrationPart.TITLE, getMessage());
    }
  }

  private TextFieldWidget editBox(String key, int width, Text hint) {
    TextFieldWidget box = new TextFieldWidget(textRenderer, 0, 0, width, 20, label(key)) {
      @Override
      public void renderButton(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        setSuggestion(getText().isEmpty() ? hint.getString() : null);
        super.renderButton(matrices, mouseX, mouseY, delta);
      }
    };
    box.setMaxLength(64);

    return box;
  }

  private static Text range(Object min, Object max) {
    return new TranslatableText(KEY + "range", String.valueOf(min), String.valueOf(max));
  }

  private void integerField(SettingsList content, String key, int min, int max,
      Function<Config, Integer> getter, BiConsumer<Config, Integer> setter) {
    TextFieldWidget box = editBox(key, INPUT_WIDTH, range(min, max));
    addField(new Field<>(key, getter, setter, String::valueOf, text -> {
      String trimmed = text.trim();
      if (INTEGER.matcher(trimmed).matches()) {
        int value = Integer.parseInt(trimmed);
        if (value >= min && value <= max) {
          return Result.ok(value);
        }
      }
      return Result.error(new TranslatableText(KEY + "error.integer", min, max));
    }, box));
    row(content, key, box);
  }

  private void decimalField(SettingsList content, String key, float min, float max,
      Function<Config, Float> getter, BiConsumer<Config, Float> setter) {
    TextFieldWidget box = editBox(key, INPUT_WIDTH, range(min, max));
    addField(new Field<>(key, getter, setter, String::valueOf, text -> {
      String trimmed = text.trim();
      if (DECIMAL.matcher(trimmed).matches()) {
        float value = Float.parseFloat(trimmed);
        if (Float.isFinite(value) && value >= min && value <= max) {
          return Result.ok(value);
        }
      }
      return Result.error(new TranslatableText(KEY + "error.decimal", String.valueOf(min),
          String.valueOf(max)));
    }, box));
    row(content, key, box);
  }

  private void colorField(SettingsList content, String key,
      Function<Config, Config.Hex> getter, BiConsumer<Config, Config.Hex> setter) {
    TextFieldWidget box = editBox(key, INPUT_WIDTH - SPACING - SWATCH_SIZE, new LiteralText("RRGGBB"));
    ColorSwatch swatch = new ColorSwatch();
    Field<Config.Hex> field = new Field<>(key, getter, setter,
        hex -> String.format("%06X", hex.value & 0x00FFFFFF), text -> {
      String trimmed = text.trim();
      if (COLOR.matcher(trimmed).matches()) {
        String digits = trimmed.startsWith("#") ? trimmed.substring(1) : trimmed;
        // The YAML reader always stores colors as opaque ARGB.
        return Result.ok(new Config.Hex(0xFF000000 | Integer.parseInt(digits, 16)));
      }
      return Result.error(new TranslatableText(KEY + "error.color"));
    }, box);
    field.onValidated = hex -> swatch.color = hex != null ? hex.value : null;
    addField(field);
    row(content, key, box, swatch);
  }

  // 1.19 has no EditBoxWidget. Use the book editor's selection and clipboard handling.
  private final class BlockListBox extends ClickableWidget {
    private record Line(int start, String text) {}

    private final List<Line> lines = new ArrayList<>();
    private String value = "";
    private Consumer<String> listener = ignored -> {};
    private final SelectionManager selection = new SelectionManager(this::getText, this::update,
        SelectionManager.makeClipboardGetter(client), SelectionManager.makeClipboardSetter(client),
        ignored -> true);
    private int first;

    BlockListBox(Text label) {
      super(0, 0, ROW_WIDTH, LIST_HEIGHT, label);
    }

    String getText() {
      return value;
    }

    void setChangeListener(Consumer<String> listener) {
      this.listener = listener;
    }

    void setText(String value) {
      update(value);
      selection.moveCursorToStart();
      first = 0; // show the list from its first entry
    }

    private void update(String text) {
      value = text;
      lines.clear();
      textRenderer.getTextHandler().wrapLines(text, width - 10, net.minecraft.text.Style.EMPTY,
          false, (style, start, end) -> lines.add(new Line(start, text.substring(start, end))));
      if (lines.isEmpty() || text.endsWith("\n")) {
        lines.add(new Line(text.length(), ""));
      }
      listener.accept(text);
    }

    private int row() {
      int index = lines.size() - 1;
      while (index > 0 && lines.get(index).start > selection.getSelectionStart()) {
        index--;
      }
      return index;
    }

    private int visibleRows() {
      return (height - 8) / textRenderer.fontHeight;
    }

    private void revealCursor() {
      first = Math.max(0, Math.min(lines.size() - visibleRows(),
          Math.max(row() - visibleRows() + 1, Math.min(first, row()))));
    }

    private int column(Line line, int index) {
      int count = Math.max(0, Math.min(line.text.length(), index - line.start));
      return textRenderer.getWidth(line.text.substring(0, count));
    }

    private void move(int index, int pixels, boolean select) {
      Line line = lines.get(Math.max(0, Math.min(lines.size() - 1, index)));
      selection.moveCursorTo(line.start + textRenderer.trimToWidth(line.text, Math.max(0, pixels)).length(), select);
      revealCursor();
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
      move(first + (int) (mouseY - y - 4) / textRenderer.fontHeight, (int) mouseX - x - 4, hasShiftDown());
    }

    @Override
    public void onDrag(double mouseX, double mouseY, double dx, double dy) {
      move(first + (int) (mouseY - y - 4) / textRenderer.fontHeight, (int) mouseX - x - 4, true);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double amount) {
      int old = first;
      first = Math.max(0, Math.min(lines.size() - visibleRows(), first - (int) Math.signum(amount)));
      return old != first;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
      selection.insert(chr);
      revealCursor();
      return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
      Line line = lines.get(row());
      if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
        selection.insert("\n");
      } else if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN) {
        move(row() + (key == GLFW.GLFW_KEY_UP ? -1 : 1),
            column(line, selection.getSelectionStart()), hasShiftDown());
      } else if (!hasControlDown() && (key == GLFW.GLFW_KEY_HOME || key == GLFW.GLFW_KEY_END)) {
        selection.moveCursorTo(line.start + (key == GLFW.GLFW_KEY_HOME ? 0 : line.text.length()), hasShiftDown());
      } else if (!selection.handleSpecialKey(key) && key != GLFW.GLFW_KEY_DELETE) {
        return false;
      }
      revealCursor();
      return true;
    }

    @Override
    public void renderButton(MatrixStack matrices, int mouseX, int mouseY, float delta) {
      boolean focused = scrollArea.getFocused() == this && LLConfigScreen.this.getFocused() == scrollArea;
      fill(matrices, x, y, x + width, y + height, focused ? 0xFFFFFFFF : 0xFFA0A0A0);
      fill(matrices, x + 1, y + 1, x + width - 1, y + height - 1, 0xFF000000);
      if (value.isEmpty() && !focused) {
        textRenderer.drawWithShadow(matrices, new TranslatableText(KEY + "block.placeholder")
            .formatted(Formatting.DARK_GRAY), x + 4, y + 4, TEXT_COLOR);
      }
      int cursor = selection.getSelectionStart();
      int anchor = selection.getSelectionEnd();
      for (int i = first; i < Math.min(lines.size(), first + visibleRows()); i++) {
        Line line = lines.get(i);
        int top = y + 4 + (i - first) * textRenderer.fontHeight;
        int left = x + 4 + column(line, cursor);
        int right = x + 4 + column(line, anchor);
        if (left != right) {
          fill(matrices, left, top - 1, right, top + textRenderer.fontHeight, 0xFF0000FF);
        }
        textRenderer.drawWithShadow(matrices, line.text, x + 4, top, TEXT_COLOR);
        if (focused && i == row() && System.currentTimeMillis() / 300 % 2 == 0) {
          fill(matrices, left, top - 1, left + 1, top + textRenderer.fontHeight, TEXT_COLOR);
        }
      }
    }

    @Override
    public void appendNarrations(NarrationMessageBuilder output) {
      output.put(NarrationPart.TITLE, getMessage().copy().append(" ").append(value));
    }
  }

  private void blockListField(SettingsList content, String key,
      Function<Config, Set<String>> getter, BiConsumer<Config, Set<String>> setter) {
    Set<String> previous = getter.apply(original);
    BlockListBox box = new BlockListBox(label(key));
    addField(new Field<>(key, getter, setter, ids ->
        String.join("\n", ids.stream().map(id -> id == null ? " " : id).toList()),
        text -> parseBlockList(text, previous),
        box, box::getText, box::setText, color -> {}, box::setChangeListener));
    content.add(new TextWidget(ROW_WIDTH, 12, label(key)));
    content.add(box);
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
        return Result.error(new TranslatableText(KEY + "error.block_id", i + 1, trimmed));
      }
      if (Registry.BLOCK.containsId(id)) {
        ids.add(id.toString());
      } else {
        return Result.error(new TranslatableText(KEY + "error.unknown_block", i + 1, trimmed));
      }
    }
    return Result.ok(ids);
  }

  private <T> void addField(Field<T> field) {
    fields.add(field);
    field.show(original);
  }

  // -------------------------------------------------------------- helpers --

  private record Result<T>(T value, Text error) {

    static <T> Result<T> ok(T value) {
      return new Result<>(value, null);
    }

    static <T> Result<T> error(Text error) {
      return new Result<>(null, error);
    }
  }

  /** One config value: its widget, how to show it, and how to parse it back. */
  private final class Field<T> {

    private final Text label;
    private final Function<Config, T> getter;
    private final BiConsumer<Config, T> setter;
    private final Function<T, String> formatter;
    private final Function<String, Result<T>> parser;
    private final ClickableWidget widget;
    private final Supplier<String> text;
    private final Consumer<String> setText;
    private final IntConsumer setTextColor;
    private final Text hint;
    private Consumer<T> onValidated = value -> {
    };
    private Result<T> result;

    Field(String key, Function<Config, T> getter, BiConsumer<Config, T> setter,
        Function<T, String> formatter, Function<String, Result<T>> parser, TextFieldWidget box) {
      this(key, getter, setter, formatter, parser, box, box::getText, box::setText,
          box::setEditableColor, box::setChangedListener);
    }

    Field(String key, Function<Config, T> getter, BiConsumer<Config, T> setter,
        Function<T, String> formatter, Function<String, Result<T>> parser, ClickableWidget widget,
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
      this.hint = new TranslatableText(KEY + key + ".tooltip");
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
      onValidated.accept(result.value());
    }

    Text error() {
      return result == null ? null : result.error();
    }

    void applyTo(Config config) {
      setter.accept(config, result.value());
    }
  }

  /** A filled square showing the color typed next to it, or a cross while the input is invalid. */
  private static final class ColorSwatch extends ClickableWidget {

    private Integer color;

    ColorSwatch() {
      super(0, 0, SWATCH_SIZE, SWATCH_SIZE, new LiteralText(""));
      active = false;
    }

    @Override
    public void renderButton(MatrixStack matrices, int mouseX, int mouseY, float delta) {
      int right = x + getWidth();
      int bottom = y + getHeight();
      fill(matrices, x, y, right, bottom, 0xFFA0A0A0);
      fill(matrices, x + 1, y + 1, right - 1, bottom - 1, 0xFF000000);
      if (color != null) {
        fill(matrices, x + 2, y + 2, right - 2, bottom - 2, color);
      } else {
        for (int i = 3; i < getWidth() - 3; i++) {
          fill(matrices, x + i, y + i, x + i + 1, y + i + 1, ERROR_COLOR);
          fill(matrices, right - i - 1, y + i, right - i, y + i + 1, ERROR_COLOR);
        }
      }
    }

    @Override
    public void appendNarrations(NarrationMessageBuilder output) {
    }
  }

  /** Up to two centered lines for validation problems, save failures and notices. */
  private static final class StatusLine extends ClickableWidget {

    private final TextRenderer textRenderer;
    private int color = TEXT_COLOR;

    StatusLine(TextRenderer textRenderer, int width) {
      super(0, 0, width, 2 * textRenderer.fontHeight + 2, new LiteralText(""));
      this.textRenderer = textRenderer;
      active = false;
    }

    void show(Text message, int color) {
      setMessage(message);
      this.color = color;
    }

    @Override
    public void renderButton(MatrixStack matrices, int mouseX, int mouseY, float delta) {
      List<OrderedText> lines = textRenderer.wrapLines(getMessage(), getWidth());
      for (int i = 0; i < Math.min(2, lines.size()); i++) {
        drawCenteredTextWithShadow(matrices, textRenderer, lines.get(i), x + getWidth() / 2,
            y + i * (textRenderer.fontHeight + 2), color);
      }
    }

    @Override
    public void appendNarrations(NarrationMessageBuilder output) {
      output.put(NarrationPart.TITLE, getMessage());
    }
  }
}
