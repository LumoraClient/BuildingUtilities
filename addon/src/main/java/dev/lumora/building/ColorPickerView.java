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
 * The Color Picker window: the colour (preview, R/G/B sliders, H/S/V, hex), the tolerance, filter buttons (all /
 * concrete / wool / terracotta / other and F / S / O / T: full cube, solid, opaque, same texture), the similar blocks
 * as icons (a click puts a block into the hotbar) and the hotbar below: a click on a hotbar item puts it into the
 * item slot next to the preview and picks its colour.
 */
final class ColorPickerView implements AddonView {
    static final String K = BuildingUtilitiesAddon.ID + ".color.";
    static final String[] CATEGORIES = {"all", "concrete", "wool", "terracotta", "other"};
    static final String[] FILTER_NAMES = {"full", "solid", "opaque", "texture"};
    static final int W = 360;
    static final int H = 266;
    static final int CELL = 20;
    static final int COLS = 8;
    /** Width of one hotbar cell in the bottom row. */
    static final int BAR = 19;

    private final Building b;
    private final Theme t;
    private final Translations tr;
    private final ColorPicker picker;
    private final Predicate<ItemSpec> give;
    private final int targetColor;
    private int rgb;
    private String category = "all";
    /** The item whose colour is picked (item slot), null for none. */
    private ItemSpec picked;
    private int scroll;
    private int drag = -1;
    private String message = "";
    private List<ColorPicker.Match> matches = List.of();
    private int matchesFor = -1;
    private String matchesCategory = "";
    private int matchesTolerance = -1;
    private boolean matchesTranslucent;
    private int matchesFilters = -1;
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
        int filters = picker.filterBits();
        if (matchesFor != rgb || !matchesCategory.equals(category) || matchesTolerance != picker.tolerance.get()
                || matchesTranslucent != picker.translucent.get() || matchesFilters != filters) {
            matches = picker.similar(picker.colors(b), rgb, category, picker.tolerance.get(), picker.translucent.get(), filters);
            matchesFor = rgb;
            matchesCategory = category;
            matchesTolerance = picker.tolerance.get();
            matchesTranslucent = picker.translucent.get();
            matchesFilters = filters;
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

    // --- places of the controls

    private boolean inPipette(double mx, double my) {
        return UiKit.inside(mx, my, x + 104, y + 56, 50, 16);
    }

    private boolean inSlot(double mx, double my) {
        return UiKit.inside(mx, my, x + 158, y + 55, 18, 18);
    }

    private int filterX(int i) {
        return x + 10 + i * 22;
    }

    private int filterY() {
        return y + 218;
    }

    private int barY() {
        return y + H - 26;
    }

    private int barX(int slot) {
        return x + 10 + slot * BAR;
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
        boolean hoverPipette = inPipette(mx, my);
        UiKit.secondaryButton(g, t, x + 104, y + 56, 50, 16, tr.translate(K + "target"), hoverPipette);
        if (hoverPipette) {
            tip = tr.translate(K + "target.tip");
        }
        // item slot: the colour of this item
        boolean hoverSlot = inSlot(mx, my);
        g.fill(x + 158, y + 55, x + 176, y + 73, hoverSlot ? UiKit.alpha(t.accent(), 0x80) : UiKit.alpha(t.surface2(), 0xE0));
        g.outline(x + 158, y + 55, 18, 18, UiKit.alpha(t.accent(), picked == null ? 0x60 : 0xFF));
        if (picked != null) {
            g.item(picked, x + 159, y + 56);
        }
        if (hoverSlot) {
            tip = picked == null ? tr.translate(K + "slot.tip") : tr.translate(K + "slot.clear", picked.name());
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
        // category buttons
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
        // F / S / O / T filters
        int bits = picker.filterBits();
        for (int i = 0; i < FILTER_NAMES.length; i++) {
            boolean on = (bits & ColorPicker.bit(i)) != 0;
            boolean hover = UiKit.inside(mx, my, filterX(i), filterY(), 18, 18);
            String letter = tr.translate(K + "filter." + FILTER_NAMES[i] + ".short");
            if (on) {
                UiKit.button(g, t, filterX(i), filterY(), 18, 18, letter, hover, true);
            } else {
                UiKit.secondaryButton(g, t, filterX(i), filterY(), 18, 18, letter, hover);
            }
            if (hover) {
                tip = tr.translate(K + "filter." + FILTER_NAMES[i]);
            }
        }
        // hotbar: a click picks the colour of the item
        int selectedSlot = b.selectedSlot();
        for (int slot = 0; slot < 9; slot++) {
            int cx = barX(slot);
            boolean hover = UiKit.inside(mx, my, cx, barY(), BAR, BAR);
            int bg = hover ? UiKit.alpha(t.accent(), 0x80) : UiKit.alpha(t.surface2(), 0xC0);
            g.fill(cx, barY(), cx + BAR - 1, barY() + BAR - 1, bg);
            if (slot == selectedSlot) {
                g.outline(cx, barY(), BAR - 1, BAR - 1, t.accent());
            }
            ItemSpec item = b.hotbar(slot);
            if (!item.isEmpty()) {
                g.item(item, cx + 1, barY() + 1);
                if (hover) {
                    tip = tr.translate(K + "bar.tip", item.name());
                }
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

    /** Puts an item into the item slot and takes its colour; false if the item has no known colour. */
    boolean pickItem(ItemSpec item) {
        int c = b.itemColor(item.id());
        if (c == 0) {
            return false;
        }
        picked = item;
        rgb = c & 0xFFFFFF;
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (slide(mx, my, true)) {
            return true;
        }
        if (inPipette(mx, my)) {
            picked = null;
            rgb = targetColor;
            return true;
        }
        if (inSlot(mx, my)) {
            if (picked != null) {
                picked = null;
                rgb = targetColor;
            }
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
        for (int i = 0; i < FILTER_NAMES.length; i++) {
            if (UiKit.inside(mx, my, filterX(i), filterY(), 18, 18)) {
                picker.toggleFilter(i);
                return true;
            }
        }
        for (int slot = 0; slot < 9; slot++) {
            if (UiKit.inside(mx, my, barX(slot), barY(), BAR, BAR)) {
                ItemSpec item = b.hotbar(slot);
                if (!item.isEmpty()) {
                    message = pickItem(item) ? "" : tr.translate(K + "no_color");
                }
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
