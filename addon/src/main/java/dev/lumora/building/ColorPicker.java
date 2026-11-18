package dev.lumora.building;

import dev.lumora.api.building.BlockTraits;
import dev.lumora.api.building.Building;
import dev.lumora.api.config.BooleanSetting;
import dev.lumora.api.config.IntegerSetting;
import dev.lumora.api.config.SettingsGroup;
import dev.lumora.api.config.TextSetting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Color Picker: the colour of the block under the crosshair (average of its texture) or of an item, and the blocks with
 * a similar colour (concrete, wool, terracotta and every other block), within a tolerance and the filters full cube,
 * solid, opaque and same texture on all sides. Clicking a block puts it into the hotbar (creative mode); outside
 * creative mode it only shows.
 */
final class ColorPicker {
    static final String K = BuildingUtilitiesAddon.ID + ".setting.";
    /** Largest colour distance (tolerance 100 %). */
    static final double MAX_DISTANCE = 300;
    /** Filter letters, stored in {@link #filters}: full cube, solid, opaque, same texture. */
    static final String FILTERS = "fsot";
    static final int FULL = 1;
    static final int SOLID = 2;
    static final int OPAQUE = 4;
    static final int SAME_TEXTURE = 8;

    final BooleanSetting enabled;
    final IntegerSetting tolerance;
    final BooleanSetting translucent;
    /** The switched-on filters as letters of {@link #FILTERS}; set in the window, not shown in the card. */
    final TextSetting filters;
    private List<Entry> colors;

    /** A block, its average colour (0xAARRGGBB, alpha = opaque share) and its traits as bits ({@link #FULL} …). */
    record Entry(String id, int argb, int traits) {
        Entry(String id, int argb) {
            this(id, argb, 0);
        }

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
        filters = s.text("color_filters", "", 4).visibleWhen(() -> false).description(K + "color_filters.description");
    }

    /** Bit of the filter at this index of {@link #FILTERS}. */
    static int bit(int index) {
        return 1 << index;
    }

    /** The switched-on filters as bits. */
    int filterBits() {
        String f = filters.get();
        int bits = 0;
        for (int i = 0; i < FILTERS.length(); i++) {
            if (f.indexOf(FILTERS.charAt(i)) >= 0) {
                bits |= bit(i);
            }
        }
        return bits;
    }

    /** Switches one filter (index into {@link #FILTERS}) on or off. */
    void toggleFilter(int index) {
        int bits = filterBits() ^ bit(index);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < FILTERS.length(); i++) {
            if ((bits & bit(i)) != 0) {
                out.append(FILTERS.charAt(i));
            }
        }
        filters.set(out.toString());
    }

    static int traits(BlockTraits t) {
        return (t.fullCube() ? FULL : 0) | (t.solid() ? SOLID : 0) | (t.opaque() ? OPAQUE : 0)
                | (t.sameTexture() ? SAME_TEXTURE : 0);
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
                    out.add(new Entry(id, c, traits(b.blockTraits(id))));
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

    /**
     * Blocks within the tolerance of {@code rgb}, nearest first; {@code category} "all" or one of {@link #category};
     * {@code required} are trait bits every block must have (0: no filter).
     */
    List<Match> similar(List<Entry> all, int rgb, String category, int tolerancePercent, boolean withTranslucent,
                        int required) {
        double max = MAX_DISTANCE * Math.max(0, Math.min(100, tolerancePercent)) / 100.0;
        List<Match> out = new ArrayList<>();
        for (Entry e : all) {
            if (!withTranslucent && !e.opaque()) {
                continue;
            }
            if (!"all".equals(category) && !category.equals(category(e.id()))) {
                continue;
            }
            if ((e.traits() & required) != required) {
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
