package dev.lumora.building;

import dev.lumora.api.render.HudGraphics;
import dev.lumora.api.ui.Theme;
import dev.lumora.api.ui.UiKit;

import java.util.ArrayList;
import java.util.List;

/** Small drawing helpers shared by the addon's windows: tooltips like the reference pictures, wrapped text. */
final class Ui {
    static final int TOOLTIP_WIDTH = 220;

    private Ui() {
    }

    /** Splits {@code text} into lines no wider than {@code width} pixels. */
    static List<String> wrap(HudGraphics g, String text, int width) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (g.textWidth(next) > width && !line.isEmpty()) {
                out.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(next);
            }
        }
        if (!line.isEmpty()) {
            out.add(line.toString());
        }
        return out;
    }

    /** A dark tooltip box with an accent border next to the mouse, kept inside the screen. */
    static void tooltip(HudGraphics g, Theme t, String text, int mx, int my, int screenW, int screenH) {
        if (text == null || text.isEmpty()) {
            return;
        }
        List<String> lines = wrap(g, text, TOOLTIP_WIDTH);
        int w = 0;
        for (String l : lines) {
            w = Math.max(w, g.textWidth(l));
        }
        w += 10;
        int h = lines.size() * 10 + 8;
        int x = Math.min(mx + 10, screenW - w - 4);
        int y = Math.min(my + 10, screenH - h - 4);
        x = Math.max(4, x);
        y = Math.max(4, y);
        g.push();
        g.translate(0, 0);
        g.fill(x, y, x + w, y + h, 0xF0100518);
        g.fill(x, y, x + w, y + 1, UiKit.alpha(t.accent(), 0xC0));
        g.fill(x, y + h - 1, x + w, y + h, UiKit.alpha(t.accent(), 0xC0));
        g.fill(x, y, x + 1, y + h, UiKit.alpha(t.accent(), 0xC0));
        g.fill(x + w - 1, y, x + w, y + h, UiKit.alpha(t.accent(), 0xC0));
        for (int i = 0; i < lines.size(); i++) {
            g.text(lines.get(i), x + 5, y + 5 + i * 10, 0xFFFFFFFF, false);
        }
        g.pop();
    }

    /** {@code 0xRRGGBB} → "#rrggbb". */
    static String hex(int rgb) {
        return String.format("#%06x", rgb & 0xFFFFFF);
    }

    /** RGB → hue (0..360), saturation and value (0..100). */
    static float[] hsv(int rgb) {
        float r = ((rgb >> 16) & 0xFF) / 255f;
        float g = ((rgb >> 8) & 0xFF) / 255f;
        float b = (rgb & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float d = max - min;
        float h;
        if (d == 0) {
            h = 0;
        } else if (max == r) {
            h = 60 * (((g - b) / d) % 6);
        } else if (max == g) {
            h = 60 * ((b - r) / d + 2);
        } else {
            h = 60 * ((r - g) / d + 4);
        }
        if (h < 0) {
            h += 360;
        }
        return new float[]{h, max == 0 ? 0 : d / max * 100, max * 100};
    }
}
