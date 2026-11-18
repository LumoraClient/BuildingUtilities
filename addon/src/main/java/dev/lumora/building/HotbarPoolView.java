package dev.lumora.building;

import dev.lumora.api.building.Building;
import dev.lumora.api.building.ItemSpec;
import dev.lumora.api.i18n.Translations;
import dev.lumora.api.render.HudGraphics;
import dev.lumora.api.screen.AddonView;
import dev.lumora.api.ui.Theme;
import dev.lumora.api.ui.UiKit;

/**
 * The Hotbar Pool window (after the reference pictures): one row per hotbar slot with item, Included switch, weight
 * slider and effective share, then transition, gradient mode, reset and clear points, and a status line with the points.
 * Every control explains itself in a tooltip.
 */
final class HotbarPoolView implements AddonView {
    static final String K = BuildingUtilitiesAddon.ID + ".pool.";
    static final int W = 380;
    static final int ROW = 20;

    private final Building b;
    private final Theme t;
    private final Translations tr;
    private final HotbarPool pool;
    private final Runnable changed;
    private int x;
    private int y;
    private int dragSlot = -1;
    private boolean dragTransition;
    private String tip = "";

    HotbarPoolView(Building b, Theme t, Translations tr, HotbarPool pool, Runnable changed) {
        this.b = b;
        this.t = t;
        this.tr = tr;
        this.pool = pool;
        this.changed = changed;
    }

    private ItemSpec[] hotbar() {
        ItemSpec[] h = new ItemSpec[HotbarPool.SLOTS];
        for (int i = 0; i < h.length; i++) {
            h[i] = b.hotbar(i);
        }
        return h;
    }

    // column positions inside the panel
    private int colItem() {
        return x + 52;
    }

    private int colToggle() {
        return x + 190;
    }

    private int colSlider() {
        return x + 226;
    }

    private int colEff() {
        return x + W - 44;
    }

    private int rowY(int slot) {
        return y + 44 + slot * ROW;
    }

    private int bottomY() {
        return rowY(HotbarPool.SLOTS) + 6;
    }

    @Override
    public void render(HudGraphics g, int width, int height, int mx, int my) {
        int h = 44 + HotbarPool.SLOTS * ROW + 70;
        x = (width - W) / 2;
        y = Math.max(4, (height - h) / 2);
        tip = "";
        UiKit.panel(g, t, 0, 0, width, height);
        UiKit.card(g, t, x, y, W, h, false);
        UiKit.title(g, t, x + 10, y + 8, tr.translate(K + "title"));
        int hy = y + 28;
        UiKit.hint(g, t, x + 10, hy, tr.translate(K + "slot"));
        UiKit.hint(g, t, colItem(), hy, tr.translate(K + "item"));
        UiKit.hint(g, t, colToggle() - 4, hy, tr.translate(K + "included"));
        UiKit.hint(g, t, colSlider(), hy, tr.translate(K + "weight"));
        UiKit.hint(g, t, colEff(), hy, tr.translate(K + "effective"));
        ItemSpec[] bar = hotbar();
        for (int i = 0; i < HotbarPool.SLOTS; i++) {
            int ry = rowY(i);
            UiKit.label(g, t, x + 10, ry + 4, tr.translate(K + "slot_n", i + 1), false);
            if (bar[i].isEmpty()) {
                UiKit.label(g, t, colItem(), ry + 4, tr.translate(K + "empty"), true);
            } else {
                g.item(bar[i], colItem(), ry);
                String name = bar[i].name().isEmpty() ? bar[i].id() : bar[i].name();
                UiKit.label(g, t, colItem() + 20, ry + 4, name + " x" + bar[i].count(), false);
            }
            boolean on = pool.included(i);
            boolean hoverToggle = UiKit.inside(mx, my, colToggle(), ry + 3, UiKit.TOGGLE_W, UiKit.TOGGLE_H);
            UiKit.toggle(g, t, colToggle(), ry + 3, on, hoverToggle);
            int sw = colEff() - colSlider() - 12;
            boolean hoverSlider = UiKit.inside(mx, my, colSlider(), ry + 2, sw, 14);
            UiKit.slider(g, t, colSlider(), ry + 2, sw - 18, pool.weight(i) / 100.0, hoverSlider || dragSlot == i);
            g.text(String.valueOf(pool.weight(i)), colSlider() + sw - 14, ry + 4, t.muted(), false);
            double eff = pool.effective(bar, i);
            g.text(String.format("%.1f%%", eff), colEff(), ry + 4, eff > 0 ? t.text() : t.muted(), false);
            if (hoverSlider) {
                tip = tr.translate(K + "weight.tip");
            } else if (hoverToggle) {
                tip = tr.translate(K + "included.tip");
            }
        }
        int by = bottomY();
        int tw = 150;
        boolean hoverTr = UiKit.inside(mx, my, x + 10, by + 2, tw, 14);
        UiKit.slider(g, t, x + 10, by + 2, tw, pool.transition.get() / 100.0, hoverTr || dragTransition);
        g.text(tr.translate(K + "transition", pool.transition.get() + " %"), x + 10, by + 16, t.muted(), false);
        if (hoverTr) {
            tip = tr.translate(K + "transition.tip");
        }
        boolean hoverGrad = UiKit.inside(mx, my, x + 170, by, 100, 20);
        UiKit.secondaryButton(g, t, x + 170, by, 100, 20,
                tr.translate(K + "gradient", tr.translate(K + "gradient." + pool.gradient.get())), hoverGrad);
        if (hoverGrad) {
            tip = tr.translate(K + "gradient.tip");
        }
        boolean hoverReset = UiKit.inside(mx, my, x + 276, by, 94, 20);
        UiKit.secondaryButton(g, t, x + 276, by, 94, 20, tr.translate(K + "reset"), hoverReset);
        if (hoverReset) {
            tip = tr.translate(K + "reset.tip");
        }
        boolean hoverClear = UiKit.inside(mx, my, x + 276, by + 24, 94, 20);
        UiKit.secondaryButton(g, t, x + 276, by + 24, 94, 20, tr.translate(K + "clear"), hoverClear);
        if (hoverClear) {
            tip = tr.translate(K + "clear.tip");
        }
        g.text(status(), x + 10, by + 30, t.ok(), false);
        Ui.tooltip(g, t, tip, mx, my, width, height);
    }

    /** "Start -961 -60 -199, end -977 -44 -216, across X, Y and Z (3D)" or what is missing. */
    String status() {
        int[] s = pool.startPoint();
        int[] e = pool.endPoint();
        String start = s == null ? tr.translate(K + "unset") : HotbarPool.text(s);
        String end = e == null ? tr.translate(K + "unset") : HotbarPool.text(e);
        String mode = pool.gradient.get();
        if ("off".equals(mode)) {
            return tr.translate(K + "status.random");
        }
        boolean[] use = HotbarPool.axes(mode, s, e);
        if (use == null) {
            return tr.translate(K + "status.points", start, end);
        }
        StringBuilder axes = new StringBuilder();
        String[] n = {"X", "Y", "Z"};
        for (int i = 0; i < 3; i++) {
            if (use[i]) {
                axes.append(axes.isEmpty() ? "" : ", ").append(n[i]);
            }
        }
        return tr.translate(K + "status.gradient", start, end, axes, mode.toUpperCase(java.util.Locale.ROOT));
    }

    private void setSlider(int slot, double mx) {
        int sw = colEff() - colSlider() - 12;
        pool.setWeight(slot, (int) Math.round(UiKit.sliderValue(mx, colSlider(), sw - 18) * 100));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i < HotbarPool.SLOTS; i++) {
            int ry = rowY(i);
            if (UiKit.inside(mx, my, colToggle(), ry + 3, UiKit.TOGGLE_W, UiKit.TOGGLE_H)) {
                pool.setIncluded(i, !pool.included(i));
                return true;
            }
            int sw = colEff() - colSlider() - 12;
            if (UiKit.inside(mx, my, colSlider(), ry + 2, sw, 14)) {
                dragSlot = i;
                setSlider(i, mx);
                return true;
            }
        }
        int by = bottomY();
        if (UiKit.inside(mx, my, x + 10, by + 2, 150, 14)) {
            dragTransition = true;
            pool.transition.set((int) Math.round(UiKit.sliderValue(mx, x + 10, 150) * 100));
            return true;
        }
        if (UiKit.inside(mx, my, x + 170, by, 100, 20)) {
            String[] modes = {"off", "1d", "2d", "3d"};
            int i = java.util.Arrays.asList(modes).indexOf(pool.gradient.get());
            pool.gradient.decode(modes[(i + (button == 1 ? 3 : 1)) % 4]);
            changed.run();
            return true;
        }
        if (UiKit.inside(mx, my, x + 276, by, 94, 20)) {
            pool.reset();
            return true;
        }
        if (UiKit.inside(mx, my, x + 276, by + 24, 94, 20)) {
            pool.start.set("");
            pool.end.set("");
            changed.run();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button) {
        if (dragSlot >= 0) {
            setSlider(dragSlot, mx);
            return true;
        }
        if (dragTransition) {
            pool.transition.set((int) Math.round(UiKit.sliderValue(mx, x + 10, 150) * 100));
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        boolean was = dragSlot >= 0 || dragTransition;
        dragSlot = -1;
        dragTransition = false;
        return was;
    }
}
