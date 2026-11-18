package dev.lumora.building;

import dev.lumora.api.building.Building;
import dev.lumora.api.config.BooleanSetting;
import dev.lumora.api.config.IntegerSetting;
import dev.lumora.api.config.SettingsGroup;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Color Picker: the colour of the block under the crosshair (average of its texture) and the blocks with a similar
 * colour (concrete, wool, terracotta and every other block), within a tolerance. Clicking a block puts it into the
 * hotbar (creative mode); outside creative mode it only shows.
 */
final class ColorPicker {
    static final String K = BuildingUtilitiesAddon.ID + ".setting.";
    /** Largest colour distance (tolerance 100 %). */
    static final double MAX_DISTANCE = 300;

    final BooleanSetting enabled;
    final IntegerSetting tolerance;
    final BooleanSetting translucent;
    private List<Entry> colors;

    /** A block and its average colour (0xAARRGGBB, alpha = opaque share). */
    record Entry(String id, int argb) {
        int rgb() {
            return argb & 0xFFFFFF;
        }

        boolean opaque() {
            return (argb >>> 24) >= 0xF0;
        }
    }

    /** A block with its distance to the wanted colour. */
    record Match(Entry entry, double distance) {
    }

    ColorPicker(SettingsGroup s) {
        enabled = s.toggle("color_picker", true).section(K + "section.color").description(K + "color_picker.description");
        tolerance = s.slider("color_tolerance", 20, 0, 100).unit(" %").requires(enabled).description(K + "color_tolerance.description");
        translucent = s.toggle("color_translucent", false).requires(enabled).description(K + "color_translucent.description");
    }

    /**
     * Colour distance after the "redmean" formula (weights by how the eye sees red and blue), 0 = equal, ~765 = black
     * against white.
     */
    static double distance(int a, int b) {
        int r1 = (a >> 16) & 0xFF;
        int g1 = (a >> 8) & 0xFF;
        int b1 = a & 0xFF;
        int r2 = (b >> 16) & 0xFF;
        int g2 = (b >> 8) & 0xFF;
        int b2 = b & 0xFF;
        double rm = (r1 + r2) / 2.0;
        int dr = r1 - r2;
        int dg = g1 - g2;
        int db = b1 - b2;
        return Math.sqrt((2 + rm / 256) * dr * dr + 4 * dg * dg + (2 + (255 - rm) / 256) * db * db);
    }

    /** Which group a block belongs to, for the filter buttons. */
    static String category(String id) {
        String path = id.substring(id.indexOf(':') + 1);
        if (path.endsWith("_concrete") || path.endsWith("_concrete_powder")) {
            return "concrete";
        }
        if (path.endsWith("_wool") || path.endsWith("_carpet")) {
            return "wool";
        }
        if (path.endsWith("terracotta")) {
            return "terracotta";
        }
        return "other";
    }

    /** Average colours of all blocks, read once. */
    List<Entry> colors(Building b) {
        if (colors == null) {
            List<Entry> out = new ArrayList<>();
            for (String id : b.blockIds()) {
                int c = b.averageColor(id);
                if (c != 0) {
                    out.add(new Entry(id, c));
                }
            }
            colors = out;
        }
        return colors;
    }

    /** Forgets the colours (resource packs may have changed). */
    void forget() {
        colors = null;
    }

    /** Blocks within the tolerance of {@code rgb}, nearest first; {@code category} "all" or one of {@link #category}. */
    List<Match> similar(List<Entry> all, int rgb, String category, int tolerancePercent, boolean withTranslucent) {
        double max = MAX_DISTANCE * Math.max(0, Math.min(100, tolerancePercent)) / 100.0;
        List<Match> out = new ArrayList<>();
        for (Entry e : all) {
            if (!withTranslucent && !e.opaque()) {
                continue;
            }
            if (!"all".equals(category) && !category.equals(category(e.id()))) {
                continue;
            }
            double d = distance(rgb, e.rgb());
            if (d <= max) {
                out.add(new Match(e, d));
            }
        }
        out.sort(Comparator.comparingDouble(Match::distance).thenComparing(m -> m.entry().id()));
        return out;
    }
}
