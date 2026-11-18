package dev.lumora.building;

import dev.lumora.api.hud.HudWidget;
import dev.lumora.api.hud.RenderContext;
import dev.lumora.api.hud.WidgetCategory;
import dev.lumora.api.hud.WidgetPlacement;
import dev.lumora.api.render.HudGraphics;
import dev.lumora.api.ui.WidgetStyle;

import java.util.function.Supplier;

/**
 * One HUD element per building tool ("Interaction Control An", "Block Replacer REPLACE", "Fast Place 2 t" …), shown
 * while the tool works. Format, colours, background, shadow and size come from the client: the widget design the
 * player chose in the hub, or Lumora's default look while none is set. The value is read in {@link #tick()}, the frame
 * only draws it.
 */
final class ToolWidget extends HudWidget {
    static final int HEIGHT = 17;
    private final WidgetStyle style;
    private final Supplier<String> label;
    private final Supplier<String> value;
    private final Supplier<String> preview;
    private final float defaultY;
    private String shownLabel = "";
    private String shownValue = "";
    private int width = -1;

    /** {@code value} gives "" while the tool is off; {@code preview} is shown in the HUD editor instead. */
    ToolWidget(String id, WidgetStyle style, Supplier<String> label, Supplier<String> value, Supplier<String> preview,
               float defaultY) {
        super(id);
        this.style = style;
        this.label = label;
        this.value = value;
        this.preview = preview;
        this.defaultY = defaultY;
    }

    @Override
    public String category() {
        return WidgetCategory.WORLD;
    }

    @Override
    public WidgetPlacement defaultPlacement() {
        return WidgetPlacement.at(0.99f, defaultY).enabledByDefault();
    }

    @Override
    public void tick() {
        String v = value.get();
        String l = label.get();
        if (!v.equals(shownValue) || !l.equals(shownLabel)) {
            shownValue = v;
            shownLabel = l;
            width = -1;
        }
    }

    private String valueFor(RenderContext context) {
        return shownValue.isEmpty() && (context.preview() || context.editing()) ? preview.get() : shownValue;
    }

    private WidgetStyle look() {
        return style.active() ? style : WidgetStyle.NONE;
    }

    @Override
    public boolean isVisible(RenderContext context) {
        return !shownValue.isEmpty() || context.preview() || context.editing();
    }

    @Override
    public int width(RenderContext context) {
        return width >= 0 ? width : 12 + 6 * (shownLabel.length() + valueFor(context).length() + 1);
    }

    @Override
    public int height(RenderContext context) {
        return HEIGHT;
    }

    @Override
    public void render(HudGraphics g, RenderContext context) {
        WidgetStyle s = look();
        String v = valueFor(context);
        width = s.lineWidth(g, shownLabel, v) + 12;
        if (style.active()) {
            s.panel(g, width, HEIGHT);
        } else {
            g.fill(0, 0, width, HEIGHT, s.backgroundColor());
            g.fill(0, 0, 2, HEIGHT, s.accentColor());
        }
        s.line(g, 6, 5, shownLabel, v);
    }
}
