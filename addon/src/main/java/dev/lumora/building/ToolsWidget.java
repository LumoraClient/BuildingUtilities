package dev.lumora.building;

import dev.lumora.api.hud.HudWidget;
import dev.lumora.api.hud.RenderContext;
import dev.lumora.api.hud.WidgetCategory;
import dev.lumora.api.hud.WidgetPlacement;
import dev.lumora.api.render.Colors;
import dev.lumora.api.render.HudGraphics;
import dev.lumora.api.ui.WidgetStyle;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * HUD widget "Bauwerkzeuge": one line per building tool that is working right now (Interaction Control, Block Replacer
 * with its mode, Fast Place, Fast Break). Hidden while nothing is on. The lines are built in {@link #tick()}, the frame
 * only draws them.
 */
final class ToolsWidget extends HudWidget {
    static final int LINE = 11;
    private final WidgetStyle style;
    private final Supplier<List<String>> source;
    private final List<String> preview;
    private List<String> lines = List.of();
    private int width = -1;

    ToolsWidget(WidgetStyle style, Supplier<List<String>> source, List<String> preview) {
        super("tools");
        this.style = style;
        this.source = source;
        this.preview = preview;
    }

    @Override
    public String category() {
        return WidgetCategory.WORLD;
    }

    @Override
    public WidgetPlacement defaultPlacement() {
        return WidgetPlacement.at(0.99f, 0.35f).enabledByDefault();
    }

    @Override
    public void tick() {
        List<String> now = source.get();
        if (!now.equals(lines)) {
            lines = new ArrayList<>(now);
            width = -1;
        }
    }

    private List<String> shown(RenderContext context) {
        return lines.isEmpty() && (context.preview() || context.editing()) ? preview : lines;
    }

    @Override
    public boolean isVisible(RenderContext context) {
        return !lines.isEmpty() || context.preview() || context.editing();
    }

    @Override
    public int width(RenderContext context) {
        if (width >= 0 && !lines.isEmpty()) {
            return width;
        }
        int w = 0;
        for (String l : shown(context)) {
            w = Math.max(w, l.length() * 6);
        }
        return 12 + w;
    }

    @Override
    public int height(RenderContext context) {
        return 6 + Math.max(1, shown(context).size()) * LINE;
    }

    @Override
    public void render(HudGraphics g, RenderContext context) {
        List<String> l = shown(context);
        int w = 0;
        for (String s : l) {
            w = Math.max(w, g.textWidth(s));
        }
        width = 12 + w;
        int h = height(context);
        if (style.active()) {
            style.panel(g, width, h);
        } else {
            g.card(0, 0, width, h, 4, Colors.withAlpha(Colors.BACKGROUND, 0xB0), Colors.withAlpha(Colors.BORDER, 0xC0));
        }
        int color = style.active() ? style.valueColor() : Colors.ACCENT_HOVER;
        for (int i = 0; i < l.size(); i++) {
            g.text(l.get(i), 6, 4 + i * LINE, color, style.active() && style.textShadow());
        }
    }
}
