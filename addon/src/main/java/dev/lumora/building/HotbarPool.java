package dev.lumora.building;

import dev.lumora.api.building.BlockHit;
import dev.lumora.api.building.ItemSpec;
import dev.lumora.api.config.BooleanSetting;
import dev.lumora.api.config.ChoiceSetting;
import dev.lumora.api.config.IntegerSetting;
import dev.lumora.api.config.SettingsGroup;
import dev.lumora.api.config.TextSetting;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Hotbar Pool: while switched on, every placed block comes from a hotbar slot chosen by chance, weighted per slot
 * (weights are relative to the other included slots, they need not add up to 100). With a gradient the blocks fade
 * from a start point to an end point instead: each included slot owns a share of the start-to-end line by its weight,
 * in hotbar order, and "transition" mixes neighbouring blocks across the borders.
 * <ul>
 *     <li>1D fades along the one axis the points differ on most,</li>
 *     <li>2D diagonally across the two axes that differ most (the smallest is ignored),</li>
 *     <li>3D diagonally across X, Y and Z; the points must differ on all three.</li>
 * </ul>
 * The slot is only selected before the click, the placing itself stays Minecraft's.
 */
final class HotbarPool {
    static final String K = BuildingUtilitiesAddon.ID + ".setting.";
    static final int SLOTS = 9;

    final BooleanSetting enabled;
    final TextSetting included;
    final TextSetting weights;
    final IntegerSetting transition;
    final ChoiceSetting gradient;
    final TextSetting start;
    final TextSetting end;
    /** Switched on with the key; works in every game mode (it only selects the hotbar slot). */
    boolean active;
    private final Random random;

    HotbarPool(SettingsGroup s, Random random) {
        this.random = random;
        enabled = s.toggle("pool", true).section(K + "section.pool").description(K + "pool.description");
        // the pool window edits these; they are stored with the addon settings but not shown in the card
        included = s.text("pool_included", "111111111", 9).visibleWhen(() -> false).description(K + "pool_included.description");
        weights = s.text("pool_weights", "10,10,10,10,10,10,10,10,10", 64).visibleWhen(() -> false)
                .description(K + "pool_weights.description");
        transition = s.slider("pool_transition", 0, 0, 100).unit(" %").requires(enabled).description(K + "pool_transition.description");
        gradient = s.selection("pool_gradient", "off", "off", "1d", "2d", "3d").requires(enabled).description(K + "pool_gradient.description");
        start = s.text("pool_start", "", 48).visibleWhen(() -> false).description(K + "pool_start.description");
        end = s.text("pool_end", "", 48).visibleWhen(() -> false).description(K + "pool_end.description");
    }

    boolean on() {
        return enabled.get() && active;
    }

    boolean toggle() {
        active = !active;
        return active;
    }

    // --- stored values

    boolean included(int slot) {
        String s = included.get();
        return slot < s.length() ? s.charAt(slot) == '1' : true;
    }

    void setIncluded(int slot, boolean on) {
        char[] c = String.format("%-9s", included.get()).replace(' ', '1').substring(0, SLOTS).toCharArray();
        c[slot] = on ? '1' : '0';
        included.set(new String(c));
    }

    int weight(int slot) {
        String[] parts = weights.get().split(",");
        try {
            return slot < parts.length ? Math.max(0, Math.min(100, Integer.parseInt(parts[slot].trim()))) : 10;
        } catch (NumberFormatException e) {
            return 10;
        }
    }

    void setWeight(int slot, int value) {
        int[] w = new int[SLOTS];
        for (int i = 0; i < SLOTS; i++) {
            w[i] = i == slot ? Math.max(0, Math.min(100, value)) : weight(i);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < SLOTS; i++) {
            sb.append(i == 0 ? "" : ",").append(w[i]);
        }
        weights.set(sb.toString());
    }

    void reset() {
        included.set("111111111");
        weights.set("10,10,10,10,10,10,10,10,10");
    }

    static int[] point(String text) {
        String[] p = text.trim().split("\\s+");
        if (p.length != 3) {
            return null;
        }
        try {
            return new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static String text(int[] p) {
        return p == null ? "" : p[0] + " " + p[1] + " " + p[2];
    }

    int[] startPoint() {
        return point(start.get());
    }

    int[] endPoint() {
        return point(end.get());
    }

    // --- choosing

    /** Included slots that hold a block, in hotbar order. */
    List<Integer> candidates(ItemSpec[] hotbar) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < SLOTS; i++) {
            if (included(i) && !hotbar[i].isEmpty() && hotbar[i].block() && weight(i) > 0) {
                out.add(i);
            }
        }
        return out;
    }

    /** The share in percent this slot gets ("Eff. %"), 0 when it does not take part. */
    double effective(ItemSpec[] hotbar, int slot) {
        List<Integer> c = candidates(hotbar);
        if (!c.contains(slot)) {
            return 0;
        }
        int sum = 0;
        for (int i : c) {
            sum += weight(i);
        }
        return sum == 0 ? 0 : weight(slot) * 100.0 / sum;
    }

    /** The axes the gradient uses for these points (x, y, z), or null when the mode cannot work with them. */
    static boolean[] axes(String mode, int[] s, int[] e) {
        if (s == null || e == null || "off".equals(mode)) {
            return null;
        }
        int[] d = {Math.abs(e[0] - s[0]), Math.abs(e[1] - s[1]), Math.abs(e[2] - s[2])};
        int keep = switch (mode) {
            case "1d" -> 1;
            case "2d" -> 2;
            default -> 3;
        };
        Integer[] order = {0, 1, 2};
        java.util.Arrays.sort(order, (a, b2) -> Integer.compare(d[b2], d[a]));
        boolean[] use = new boolean[3];
        for (int i = 0; i < keep; i++) {
            if (d[order[i]] == 0) {
                return null;
            }
            use[order[i]] = true;
        }
        return use;
    }

    /** Position along the start-to-end line, 0..1. */
    static double along(int[] p, int[] s, int[] e, boolean[] use) {
        double dot = 0;
        double len = 0;
        for (int i = 0; i < 3; i++) {
            if (use[i]) {
                double d = e[i] - s[i];
                dot += (p[i] - s[i]) * d;
                len += d * d;
            }
        }
        return len == 0 ? 0 : Math.max(0, Math.min(1, dot / len));
    }

    /** The slot for a block placed at {@code pos} (null: random by weight), -1 when nothing takes part. */
    int choose(ItemSpec[] hotbar, int[] pos) {
        List<Integer> c = candidates(hotbar);
        if (c.isEmpty()) {
            return -1;
        }
        double sum = 0;
        for (int i : c) {
            sum += weight(i);
        }
        boolean[] use = pos == null ? null : axes(gradient.get(), startPoint(), endPoint());
        double r;
        if (use != null) {
            double tpos = along(pos, startPoint(), endPoint(), use);
            double width = 1.0 / c.size();
            tpos += (random.nextDouble() - 0.5) * 2 * width * transition.get() / 100.0;
            r = Math.max(0, Math.min(0.999999, tpos)) * sum;
        } else {
            r = random.nextDouble() * sum;
        }
        for (int i : c) {
            r -= weight(i);
            if (r < 0) {
                return i;
            }
        }
        return c.get(c.size() - 1);
    }

    /** Where a right-click on this side of the block places the new block. */
    static int[] placedAt(BlockHit hit) {
        int[] p = {hit.x(), hit.y(), hit.z()};
        switch (hit.face()) {
            case "up" -> p[1]++;
            case "down" -> p[1]--;
            case "north" -> p[2]--;
            case "south" -> p[2]++;
            case "west" -> p[0]--;
            case "east" -> p[0]++;
            default -> {
            }
        }
        return p;
    }
}
