package dev.lumora.building;

import dev.lumora.api.building.BlockHit;
import dev.lumora.api.building.Building;
import dev.lumora.api.building.ItemSpec;
import dev.lumora.api.building.UseHandler;
import dev.lumora.api.config.BooleanSetting;
import dev.lumora.api.config.ChoiceSetting;
import dev.lumora.api.config.SettingsGroup;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Block Replacer, switched on with its key. A right-click no longer places next to the block but replaces it:
 * <ul>
 *     <li>DEFAULT: the block under the crosshair becomes the block in the main hand.</li>
 *     <li>REPLACE: the block keeps its shape and turns into the material in the hand (stone wall + diorite = diorite
 *     wall, diorite slab + stone = stone slab), with its rotation and other block states. If that shape does not exist
 *     in the material, it becomes the block in the hand.</li>
 * </ul>
 * In both modes nothing happens when the block already is what it would become. Replacing is breaking the block and
 * placing the new one in its place, the same two actions a player in creative mode would do. Blocks with contents
 * (chests …) are protected unless that is switched off. Creative mode only.
 */
final class BlockReplacer {
    static final String K = BuildingUtilitiesAddon.ID + ".setting.";
    /** Shapes a block id can end with; longer ones first ("_fence_gate" before "_fence"). */
    static final List<String> SHAPES = List.of("_wall_hanging_sign", "_hanging_sign", "_wall_sign", "_sign",
            "_pane", "_fence_gate", "_fence", "_pressure_plate", "_button", "_trapdoor", "_door",
            "_stairs", "_slab", "_wall", "_carpet");
    /** Endings of full blocks that are not part of the material name (oak_planks → oak, quartz_block → quartz). */
    static final List<String> MATERIAL_ENDINGS = List.of("_planks", "_block", "_wool", "_log", "_wood", "_stem",
            "_hyphae", "_concrete_powder", "_concrete", "_glazed_terracotta", "_terracotta", "_stained_glass");
    /** Click decision "do nothing": the block already is what it would become. */
    static final ItemSpec NOTHING = ItemSpec.EMPTY;

    final BooleanSetting enabled;
    final ChoiceSetting mode;
    final BooleanSetting protect;
    /** Switched on with the key; off again outside creative mode. */
    boolean active;
    private Set<String> items;

    BlockReplacer(SettingsGroup s) {
        enabled = s.toggle("replacer", true).section(K + "section.replacer").description(K + "replacer.description");
        mode = s.selection("replacer_mode", "default", "default", "replace").requires(enabled)
                .description(K + "replacer_mode.description");
        protect = s.toggle("replacer_protect", true).requires(enabled).description(K + "replacer_protect.description");
    }

    boolean on() {
        return enabled.get() && active;
    }

    boolean toggle() {
        active = !active;
        return active;
    }

    /** Ids of all block items, read once per world (the shape swap only picks blocks that exist as items). */
    Set<String> items(Building b) {
        if (items == null) {
            Set<String> out = new HashSet<>();
            for (ItemSpec i : b.creativeItems("", true)) {
                out.add(i.id());
            }
            items = out;
        }
        return items;
    }

    /** Forgets the item list (another world, other features or resource packs). */
    void forget() {
        items = null;
    }

    /** The shape ending of a block id ({@code minecraft:stone_brick_wall} → {@code _wall}), "" for a full block. */
    static String shape(String id) {
        for (String s : SHAPES) {
            if (id.endsWith(s)) {
                return s;
            }
        }
        return "";
    }

    /**
     * Material names a held block can stand for, best first: {@code minecraft:oak_planks} → oak_planks, oak;
     * {@code minecraft:stone_bricks} → stone_bricks, stone_brick; {@code minecraft:diorite_slab} → diorite.
     */
    static Set<String> materials(String id) {
        String path = id.substring(id.indexOf(':') + 1);
        Set<String> out = new LinkedHashSet<>();
        String own = shape(id);
        if (!own.isEmpty()) {
            path = path.substring(0, path.length() - own.length());
        }
        out.add(path);
        if (path.startsWith("stripped_")) {
            path = path.substring("stripped_".length());
            out.add(path);
        }
        for (String ending : MATERIAL_ENDINGS) {
            if (path.endsWith(ending) && path.length() > ending.length()) {
                out.add(path.substring(0, path.length() - ending.length()));
            }
        }
        if (path.endsWith("bricks") || path.endsWith("tiles")) {
            out.add(path.substring(0, path.length() - 1));
        }
        return out;
    }

    /**
     * The block id in the shape of {@code target} made of the material of {@code held} ({@code stone_wall} +
     * {@code diorite} → {@code diorite_wall}); null if the target has no shape or that block does not exist.
     */
    static String swap(String target, String held, Predicate<String> exists) {
        String shape = shape(target);
        if (shape.isEmpty()) {
            return null;
        }
        String ns = held.substring(0, held.indexOf(':') + 1);
        for (String material : materials(held)) {
            String id = ns + material + shape;
            if (exists.test(id)) {
                return id;
            }
        }
        return null;
    }

    /**
     * What to put in place of the hit block: null leaves the click to Minecraft, {@link #NOTHING} drops it (the block
     * already is what it would become).
     */
    ItemSpec replacement(BlockHit hit, ItemSpec held, Predicate<String> exists) {
        if (hit.block().isAir() || (protect.get() && hit.block().container())) {
            return null;
        }
        if (held.isEmpty() || !held.block()) {
            return null;
        }
        String target = hit.block().id();
        if (held.id().equals(target)) {
            return NOTHING;
        }
        if ("replace".equals(mode.get())) {
            String shaped = swap(target, held.id(), exists);
            if (shaped != null) {
                return shaped.equals(target) ? NOTHING : ItemSpec.ofBlock(shaped).withBlockState(keptState(hit));
            }
        }
        return held;
    }

    /** The block states that carry over to the new block: all but the other half of two-part blocks and water. */
    static Map<String, String> keptState(BlockHit hit) {
        Map<String, String> keep = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : hit.block().properties().entrySet()) {
            List<String> v = hit.block().values().getOrDefault(e.getKey(), List.of());
            boolean twoPart = v.size() == 2 && (v.containsAll(List.of("upper", "lower")) || v.containsAll(List.of("head", "foot")));
            if (!twoPart && !e.getKey().equals("waterlogged")) {
                keep.put(e.getKey(), e.getValue());
            }
        }
        return keep;
    }

    UseHandler.Decision onUse(Building b, BlockHit hit, ItemSpec held) {
        if (!on() || !b.creative()) {
            return UseHandler.Decision.NORMAL;
        }
        Set<String> known = items(b);
        ItemSpec with = replacement(hit, held, known::contains);
        if (with == null) {
            return UseHandler.Decision.NORMAL;
        }
        if (with == NOTHING) {
            return UseHandler.Decision.CANCEL;
        }
        int slot = b.selectedSlot();
        ItemSpec before = b.hotbar(slot);
        boolean swap = !with.sameAs(before);
        if (swap && !b.setCreativeSlot(slot, with)) {
            return UseHandler.Decision.NORMAL;
        }
        if (b.breakBlock(hit)) {
            b.place(hit);
        }
        if (swap) {
            b.setCreativeSlot(slot, before);
        }
        return UseHandler.Decision.CANCEL;
    }
}
