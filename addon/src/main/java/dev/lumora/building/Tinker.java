package dev.lumora.building;

import dev.lumora.api.building.BlockHit;
import dev.lumora.api.building.BlockInfo;
import dev.lumora.api.building.Building;
import dev.lumora.api.building.ItemSpec;
import dev.lumora.api.config.BooleanSetting;
import dev.lumora.api.config.SettingsGroup;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tinker: like the debug stick, without it. While switched on with its key, a right-click with an empty main hand on a
 * block opens a window with its block states (rotation, connections, half …); applying breaks the block and places it
 * again with the chosen states, the way a player could with the creative inventory. Blocks with contents are locked so
 * nothing gets lost; states Minecraft computes again after placing (fence connections) may change back.
 */
final class Tinker {
    static final String K = BuildingUtilitiesAddon.ID + ".setting.";

    final BooleanSetting enabled;
    /** Switched on with the key; off again outside creative mode. */
    boolean active;

    Tinker(SettingsGroup s) {
        enabled = s.toggle("tinker", true).section(K + "section.tinker").description(K + "tinker.description");
    }

    boolean on() {
        return enabled.get() && active;
    }

    boolean toggle() {
        active = !active;
        return active;
    }

    /** Whether a right-click opens the window: switched on, creative, empty hand, a real block. */
    boolean opens(BlockHit hit, ItemSpec held, boolean creative) {
        return on() && creative && held.isEmpty() && !hit.block().isAir();
    }

    /** The states that can be changed: all but the two halves of doors, beds and tall plants. */
    static Map<String, List<String>> editable(BlockInfo block) {
        Map<String, List<String>> out = new LinkedHashMap<>();
        block.values().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> {
            List<String> v = e.getValue();
            boolean twoPart = v.size() == 2 && (v.containsAll(List.of("upper", "lower")) || v.containsAll(List.of("head", "foot")));
            if (!twoPart && v.size() > 1) {
                out.put(e.getKey(), v);
            }
        });
        return out;
    }

    /** The next (or previous) allowed value of a state. */
    static String cycle(List<String> values, String current, int step) {
        int i = values.indexOf(current);
        int n = values.size();
        return values.get(((i < 0 ? 0 : i) + step % n + n) % n);
    }

    /**
     * Breaks the block and places it again with {@code states}; the item goes through the selected (empty) hotbar slot
     * and the slot is put back afterwards.
     *
     * @return false if nothing was done (contents, no item for the block, not creative)
     */
    static boolean apply(Building b, BlockHit hit, Map<String, String> states) {
        if (hit.block().container() || !b.creative()) {
            return false;
        }
        if (states.equals(hit.block().properties())) {
            return true;
        }
        ItemSpec base = b.pick(hit, false);
        if (base.isEmpty() || !base.block()) {
            return false;
        }
        Map<String, String> keep = new LinkedHashMap<>();
        Map<String, List<String>> editable = editable(hit.block());
        states.forEach((k, v) -> {
            if (editable.containsKey(k) || !hit.block().values().containsKey(k)) {
                keep.put(k, v);
            }
        });
        ItemSpec item = base.withBlockState(keep);
        int slot = b.selectedSlot();
        ItemSpec before = b.hotbar(slot);
        if (!b.setCreativeSlot(slot, item)) {
            return false;
        }
        if (b.breakBlock(hit)) {
            b.place(hit);
        }
        b.setCreativeSlot(slot, before);
        return true;
    }
}
