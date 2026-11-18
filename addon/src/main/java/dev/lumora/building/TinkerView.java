package dev.lumora.building;

import dev.lumora.api.building.BlockHit;
import dev.lumora.api.building.Building;
import dev.lumora.api.i18n.Translations;
import dev.lumora.api.render.HudGraphics;
import dev.lumora.api.screen.AddonView;
import dev.lumora.api.ui.Theme;
import dev.lumora.api.ui.UiKit;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The Tinker window: one row per block state with previous/next buttons, then Apply and Cancel. */
final class TinkerView implements AddonView {
    static final String K = BuildingUtilitiesAddon.ID + ".tinker.";
    static final int W = 260;
    static final int ROW = 22;

    private final Building b;
    private final Theme t;
    private final Translations tr;
    private final BlockHit hit;
    private final Runnable close;
    private final Map<String, List<String>> editable;
    private final Map<String, String> states;
    private final List<String> names;
    private String message = "";
    private int x;
    private int y;
    private int h;

    TinkerView(Building b, Theme t, Translations tr, BlockHit hit, Runnable close) {
        this.b = b;
        this.t = t;
        this.tr = tr;
        this.hit = hit;
        this.close = close;
        this.editable = Tinker.editable(hit.block());
        this.states = new LinkedHashMap<>(hit.block().properties());
        this.names = new ArrayList<>(editable.keySet());
    }

    private boolean locked() {
        return hit.block().container();
    }

    @Override
    public void render(HudGraphics g, int width, int height, int mx, int my) {
        h = 74 + Math.max(1, names.size()) * ROW;
        x = (width - W) / 2;
        y = Math.max(4, (height - h) / 2);
        UiKit.panel(g, t, 0, 0, width, height);
        UiKit.card(g, t, x, y, W, h, false);
        UiKit.title(g, t, x + 10, y + 8, tr.translate(K + "title"));
        UiKit.hint(g, t, x + 10, y + 24, hit.block().id() + "  (" + hit.x() + " " + hit.y() + " " + hit.z() + ")");
        int ry = y + 38;
        if (locked()) {
            UiKit.label(g, t, x + 10, ry + 4, tr.translate(K + "locked"), true);
        } else if (names.isEmpty()) {
            UiKit.label(g, t, x + 10, ry + 4, tr.translate(K + "none"), true);
        }
        for (int i = 0; i < names.size() && !locked(); i++) {
            String name = names.get(i);
            int yy = ry + i * ROW;
            UiKit.label(g, t, x + 10, yy + 5, name, false);
            boolean changed = !states.get(name).equals(hit.block().properties().get(name));
            UiKit.secondaryButton(g, t, x + 120, yy, 18, 18, "<", UiKit.inside(mx, my, x + 120, yy, 18, 18));
            g.centeredText(states.get(name), x + 120 + 18 + 50, yy + 5, changed ? t.accentHover() : t.text(), false);
            UiKit.secondaryButton(g, t, x + 120 + 18 + 100, yy, 18, 18, ">", UiKit.inside(mx, my, x + 238, yy, 18, 18));
        }
        int by = y + h - 28;
        UiKit.button(g, t, x + 10, by, 115, 20, tr.translate(K + "apply"), UiKit.inside(mx, my, x + 10, by, 115, 20), !locked() && !names.isEmpty());
        UiKit.secondaryButton(g, t, x + W - 125, by, 115, 20, tr.translate(K + "cancel"), UiKit.inside(mx, my, x + W - 125, by, 115, 20));
        if (!message.isEmpty()) {
            g.centeredText(message, x + W / 2, y + h + 6, t.warning(), false);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int ry = y + 38;
        for (int i = 0; i < names.size() && !locked(); i++) {
            String name = names.get(i);
            int yy = ry + i * ROW;
            int step = UiKit.inside(mx, my, x + 120, yy, 18, 18) ? -1 : UiKit.inside(mx, my, x + 238, yy, 18, 18) ? 1 : 0;
            if (step != 0) {
                states.put(name, Tinker.cycle(editable.get(name), states.get(name), step));
                return true;
            }
        }
        int by = y + h - 28;
        if (UiKit.inside(mx, my, x + 10, by, 115, 20) && !locked() && !names.isEmpty()) {
            if (Tinker.apply(b, hit, states)) {
                close.run();
            } else {
                message = tr.translate(K + "failed");
            }
            return true;
        }
        if (UiKit.inside(mx, my, x + W - 125, by, 115, 20)) {
            close.run();
            return true;
        }
        return false;
    }
}
