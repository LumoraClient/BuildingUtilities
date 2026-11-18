package dev.lumora.building;

import dev.lumora.api.building.Building;
import dev.lumora.api.building.ItemSpec;
import dev.lumora.api.i18n.Translations;
import dev.lumora.api.render.HudGraphics;
import dev.lumora.api.screen.AddonView;
import dev.lumora.api.ui.Theme;
import dev.lumora.api.ui.UiKit;

import java.util.List;
import java.util.function.Predicate;

/**
 * The Color Picker window: the colour (preview, R/G/B sliders, H/S/V, hex), the tolerance, filter buttons
 * (all / concrete / wool / terracotta / other) and the similar blocks as icons; a click puts a block into the hotbar.
 */
final class ColorPickerView implements AddonView {
    static final String K = BuildingUtilitiesAddon.ID + ".color.";
    static final String[] CATEGORIES = {"all", "concrete", "wool", "terracotta", "other"};
    static final int W = 360;
    static final int H = 236;
    static final int CELL = 20;
    static final int COLS = 8;

    private final Building b;
    private final Theme t;
    private final Translations tr;
    private final ColorPicker picker;
    private final Predicate<ItemSpec> give;
    private final int targetColor;
    private int rgb;
    private String category = "all";
    private int scroll;
    private int drag = -1;
    private String message = "";
    private List<ColorPicker.Match> matches = List.of();
    private int matchesFor = -1;
    private String matchesCategory = "";
    private int matchesTolerance = -1;
    private boolean matchesTranslucent;
    private int x;
    private int y;

    /** {@code give} puts the block into the hotbar and says whether it worked (creative mode). */
    ColorPickerView(Building b, Theme t, Translations tr, ColorPicker picker, int startColor, Predicate<ItemSpec> give) {
        this.b = b;
        this.t = t;
        this.tr = tr;
        this.picker = picker;
        this.give = give;
        this.targetColor = startColor & 0xFFFFFF;
        this.rgb = targetColor;
    }

    private List<ColorPicker.Match> matches() {
        if (matchesFor != rgb || !matchesCategory.equals(category) || matchesTolerance != picker.tolerance.get()
                || matchesTranslucent != picker.translucent.get()) {
            matches = picker.similar(picker.colors(b), rgb, category, picker.tolerance.get(), picker.translucent.get());
            matchesFor = rgb;
            matchesCategory = category;
            matchesTolerance = picker.tolerance.get();
            matchesTranslucent = picker.translucent.get();
            scroll = 0;
        }
        return matches;
    }

    private int channel(int i) {
        return (rgb >> (16 - 8 * i)) & 0xFF;
    }

    private void setChannel(int i, int v) {
        int shift = 16 - 8 * i;
        rgb = (rgb & ~(0xFF << shift)) | (Math.max(0, Math.min(255, v)) << shift);
    }

    private int gridX() {
        return x + 186;
    }

    private int gridY() {
        return y + 56;
    }

    private int gridRows() {
        return (H - 56 - 12) / CELL;
    }

    @Override
    public void render(HudGraphics g, int width, int height, int mx, int my) {
        x = (width - W) / 2;
        y = Math.max(4, (height - H) / 2);
        String tip = "";
        UiKit.panel(g, t, 0, 0, width, height);
        UiKit.card(g, t, x, y, W, H, false);
        UiKit.title(g, t, x + 10, y + 8, tr.translate(K + "title"));
        // colour preview and values
        g.fill(x + 10, y + 28, x + 74, y + 72, 0xFF000000 | rgb);
        g.fill(x + 78, y + 28, x + 98, y + 72, 0xFF000000 | targetColor);
        float[] hsv = Ui.hsv(rgb);
        g.text(tr.translate(K + "hex", Ui.hex(rgb)), x + 104, y + 30, t.text(), false);
        g.text(String.format("H %.1f  S %.1f  V %.1f", hsv[0], hsv[1], hsv[2]), x + 104, y + 44, t.muted(), false);
        boolean hoverPipette = UiKit.inside(mx, my, x + 104, y + 56, 70, 16);
        UiKit.secondaryButton(g, t, x + 104, y + 56, 70, 16, tr.translate(K + "target"), hoverPipette);
        if (hoverPipette) {
            tip = tr.translate(K + "target.tip");
        }
        String[] names = {"R", "G", "B"};
        for (int i = 0; i < 3; i++) {
            int sy = y + 82 + i * 18;
            g.text(names[i], x + 10, sy + 2, t.text(), false);
            boolean hover = UiKit.inside(mx, my, x + 22, sy, 120, 12);
            UiKit.slider(g, t, x + 22, sy, 120, channel(i) / 255.0, hover || drag == i);
            g.text(String.valueOf(channel(i)), x + 148, sy + 2, t.muted(), false);
        }
        int ty = y + 140;
        g.text(tr.translate(K + "tolerance", picker.tolerance.get() + " %"), x + 10, ty, t.text(), false);
        boolean hoverTol = UiKit.inside(mx, my, x + 10, ty + 12, 160, 12);
        UiKit.slider(g, t, x + 10, ty + 12, 160, picker.tolerance.get() / 100.0, hoverTol || drag == 3);
        if (hoverTol) {
            tip = tr.translate(K + "tolerance.tip");
        }
        // filter buttons
        for (int i = 0; i < CATEGORIES.length; i++) {
            int bx = x + 10 + (i % 3) * 56;
            int byy = y + 172 + (i / 3) * 22;
            boolean selected = category.equals(CATEGORIES[i]);
            boolean hover = UiKit.inside(mx, my, bx, byy, 54, 18);
            if (selected) {
                UiKit.button(g, t, bx, byy, 54, 18, tr.translate(K + "cat." + CATEGORIES[i]), hover, true);
            } else {
                UiKit.secondaryButton(g, t, bx, byy, 54, 18, tr.translate(K + "cat." + CATEGORIES[i]), hover);
            }
        }
        // similar blocks
        List<ColorPicker.Match> list = matches();
        UiKit.label(g, t, gridX(), y + 28, tr.translate(K + "similar", list.size()), false);
        UiKit.hint(g, t, gridX(), y + 42, tr.translate(K + "click"));
        int rows = gridRows();
        for (int i = scroll * COLS; i < list.size() && i < (scroll + rows) * COLS; i++) {
            int col = (i % COLS);
            int row = i / COLS - scroll;
            int cx = gridX() + col * CELL;
            int cy = gridY() + row * CELL;
            boolean hover = UiKit.inside(mx, my, cx, cy, CELL, CELL);
            g.fill(cx, cy, cx + CELL - 2, cy + CELL - 2, hover ? UiKit.alpha(t.accent(), 0x80) : UiKit.alpha(t.surface2(), 0xC0));
            ColorPicker.Entry e = list.get(i).entry();
            g.item(ItemSpec.ofBlock(e.id()), cx + 1, cy + 1);
            if (hover) {
                tip = e.id() + "  " + Ui.hex(e.rgb());
            }
        }
        if (list.isEmpty()) {
            UiKit.label(g, t, gridX(), gridY() + 4, tr.translate(K + "none"), true);
        }
        if (!message.isEmpty()) {
            g.centeredText(message, x + W / 2, y + H + 6, t.warning(), false);
        }
        Ui.tooltip(g, t, tip, mx, my, width, height);
    }

    private boolean slide(double mx, double my, boolean start) {
        for (int i = 0; i < 3; i++) {
            int sy = y + 82 + i * 18;
            if ((start && UiKit.inside(mx, my, x + 22, sy, 120, 12)) || (!start && drag == i)) {
                drag = i;
                setChannel(i, (int) Math.round(UiKit.sliderValue(mx, x + 22, 120) * 255));
                return true;
            }
        }
        int ty = y + 140;
        if ((start && UiKit.inside(mx, my, x + 10, ty + 12, 160, 12)) || (!start && drag == 3)) {
            drag = 3;
            picker.tolerance.set((int) Math.round(UiKit.sliderValue(mx, x + 10, 160) * 100));
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (slide(mx, my, true)) {
            return true;
        }
        if (UiKit.inside(mx, my, x + 104, y + 56, 70, 16)) {
            rgb = targetColor;
            return true;
        }
        for (int i = 0; i < CATEGORIES.length; i++) {
            int bx = x + 10 + (i % 3) * 56;
            int byy = y + 172 + (i / 3) * 22;
            if (UiKit.inside(mx, my, bx, byy, 54, 18)) {
                category = CATEGORIES[i];
                return true;
            }
        }
        List<ColorPicker.Match> list = matches();
        int rows = gridRows();
        for (int i = scroll * COLS; i < list.size() && i < (scroll + rows) * COLS; i++) {
            int cx = gridX() + (i % COLS) * CELL;
            int cy = gridY() + (i / COLS - scroll) * CELL;
            if (UiKit.inside(mx, my, cx, cy, CELL, CELL)) {
                message = give.test(ItemSpec.ofBlock(list.get(i).entry().id())) ? "" : tr.translate(K + "creative_only");
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button) {
        return drag >= 0 && slide(mx, my, false);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        boolean was = drag >= 0;
        drag = -1;
        return was;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int rows = gridRows();
        int maxScroll = Math.max(0, (matches().size() + COLS - 1) / COLS - rows);
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(delta)));
        return true;
    }
}
