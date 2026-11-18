package dev.lumora.building;

import dev.lumora.api.building.Building;
import dev.lumora.api.building.ItemSpec;
import dev.lumora.api.i18n.Translations;
import dev.lumora.api.input.Keys;
import dev.lumora.api.render.HudGraphics;
import dev.lumora.api.screen.AddonView;
import dev.lumora.api.ui.Theme;
import dev.lumora.api.ui.UiKit;

import java.util.List;

/**
 * Item search (after the reference picture): a search field, "only blocks", a grid of the creative items found and the
 * hotbar below. Clicking an item puts it into the selected hotbar slot; clicking a hotbar slot selects it. Creative
 * mode only.
 */
final class ItemSearchView implements AddonView {
    static final String K = BuildingUtilitiesAddon.ID + ".search.";
    static final int COLS = 9;
    static final int CELL = 18;
    static final int ROWS = 6;
    static final int W = COLS * CELL + 34;
    static final int H = 66 + ROWS * CELL + 30;

    private final Building b;
    private final Theme t;
    private final Translations tr;
    private String query = "";
    private boolean blocksOnly;
    private List<ItemSpec> items = List.of();
    private String itemsFor;
    private boolean itemsBlocks;
    private int scroll;
    private String message = "";
    private int x;
    private int y;

    ItemSearchView(Building b, Theme t, Translations tr) {
        this.b = b;
        this.t = t;
        this.tr = tr;
    }

    private List<ItemSpec> items() {
        if (!query.equals(itemsFor) || blocksOnly != itemsBlocks) {
            items = b.creativeItems(query, blocksOnly);
            itemsFor = query;
            itemsBlocks = blocksOnly;
            scroll = 0;
        }
        return items;
    }

    private int gridX() {
        return x + 10;
    }

    private int gridY() {
        return y + 58;
    }

    private int hotbarY() {
        return gridY() + ROWS * CELL + 8;
    }

    @Override
    public void render(HudGraphics g, int width, int height, int mx, int my) {
        x = (width - W) / 2;
        y = Math.max(4, (height - H) / 2);
        String tip = "";
        UiKit.panel(g, t, 0, 0, width, height);
        UiKit.card(g, t, x, y, W, H, false);
        UiKit.label(g, t, x + 10, y + 10, tr.translate(K + "title"), false);
        UiKit.textField(g, t, x + 90, y + 6, W - 100, 16, query, tr.translate(K + "placeholder"), true);
        boolean hoverFilter = UiKit.inside(mx, my, x + 10, y + 30, UiKit.TOGGLE_W, UiKit.TOGGLE_H);
        UiKit.toggle(g, t, x + 10, y + 30, blocksOnly, hoverFilter);
        UiKit.label(g, t, x + 40, y + 31, tr.translate(K + "blocks_only"), false);
        List<ItemSpec> list = items();
        UiKit.hint(g, t, x + W - 60, y + 32, tr.translate(K + "count", list.size()));
        for (int i = scroll * COLS; i < list.size() && i < (scroll + ROWS) * COLS; i++) {
            int cx = gridX() + (i % COLS) * CELL;
            int cy = gridY() + (i / COLS - scroll) * CELL;
            boolean hover = UiKit.inside(mx, my, cx, cy, CELL, CELL);
            g.fill(cx, cy, cx + CELL - 1, cy + CELL - 1, hover ? UiKit.alpha(t.accent(), 0x80) : UiKit.alpha(t.surface2(), 0xC0));
            g.item(list.get(i), cx + 1, cy + 1);
            if (hover) {
                tip = list.get(i).name() + "  (" + list.get(i).id() + ")";
            }
        }
        // scroll bar
        int total = Math.max(1, (list.size() + COLS - 1) / COLS);
        int barH = ROWS * CELL;
        int knob = Math.max(10, barH * Math.min(ROWS, total) / total);
        int maxScroll = Math.max(1, total - ROWS);
        int ky = gridY() + (barH - knob) * Math.min(scroll, maxScroll) / maxScroll;
        g.fill(x + W - 18, gridY(), x + W - 10, gridY() + barH, UiKit.alpha(t.surface2(), 0xC0));
        g.fill(x + W - 18, ky, x + W - 10, ky + knob, t.border());
        // hotbar
        int sel = b.selectedSlot();
        for (int i = 0; i < 9; i++) {
            int cx = gridX() + i * CELL;
            int cy = hotbarY();
            boolean hover = UiKit.inside(mx, my, cx, cy, CELL, CELL);
            g.fill(cx, cy, cx + CELL - 1, cy + CELL - 1, i == sel ? UiKit.alpha(t.accent(), 0xA0)
                    : hover ? UiKit.alpha(t.accent(), 0x50) : UiKit.alpha(t.surface2(), 0xC0));
            ItemSpec item = b.hotbar(i);
            if (!item.isEmpty()) {
                g.item(item, cx + 1, cy + 1);
            }
            if (hover) {
                tip = tr.translate(K + "hotbar.tip");
            }
        }
        if (!message.isEmpty()) {
            g.centeredText(message, x + W / 2, y + H + 6, t.warning(), false);
        }
        Ui.tooltip(g, t, tip, mx, my, width, height);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (UiKit.inside(mx, my, x + 10, y + 30, UiKit.TOGGLE_W, UiKit.TOGGLE_H)) {
            blocksOnly = !blocksOnly;
            return true;
        }
        List<ItemSpec> list = items();
        for (int i = scroll * COLS; i < list.size() && i < (scroll + ROWS) * COLS; i++) {
            int cx = gridX() + (i % COLS) * CELL;
            int cy = gridY() + (i / COLS - scroll) * CELL;
            if (UiKit.inside(mx, my, cx, cy, CELL, CELL)) {
                ItemSpec item = list.get(i);
                message = b.setCreativeSlot(b.selectedSlot(), new ItemSpec(item.id(), button == 2 ? 64 : 1,
                        item.blockState(), item.block(), item.name())) ? "" : tr.translate(K + "creative_only");
                return true;
            }
        }
        for (int i = 0; i < 9; i++) {
            if (UiKit.inside(mx, my, gridX() + i * CELL, hotbarY(), CELL, CELL)) {
                b.selectHotbar(i);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int total = (items().size() + COLS - 1) / COLS;
        scroll = Math.max(0, Math.min(Math.max(0, total - ROWS), scroll - (int) Math.signum(delta)));
        return true;
    }

    @Override
    public boolean charTyped(char ch) {
        if (ch >= ' ' && query.length() < 48) {
            query += ch;
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int key, boolean ctrl, boolean shift) {
        if (key == Keys.BACKSPACE && !query.isEmpty()) {
            query = ctrl ? "" : query.substring(0, query.length() - 1);
            return true;
        }
        return false;
    }
}
