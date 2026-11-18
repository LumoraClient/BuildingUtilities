package dev.lumora.building;

import dev.lumora.api.building.BlockHit;
import dev.lumora.api.building.Building;
import dev.lumora.api.building.ItemSpec;
import dev.lumora.api.config.BooleanSetting;
import dev.lumora.api.config.SettingsGroup;

/**
 * Block Picker: the middle mouse button takes the block under the crosshair into the hand, with its block state
 * (rotation, variant …) if wanted. An equal item already in the hotbar is selected instead of adding another one;
 * otherwise the item goes into the selected slot when it is empty, else into the first empty slot, else replaces the
 * selected one. Creative mode only; elsewhere Minecraft's own pick-block stays.
 */
final class BlockPicker {
    static final String K = BuildingUtilitiesAddon.ID + ".setting.";

    final BooleanSetting enabled;
    final BooleanSetting states;
    final BooleanSetting existing;

    BlockPicker(SettingsGroup s) {
        enabled = s.toggle("picker", true).section(K + "section.picker").description(K + "picker.description");
        states = s.toggle("picker_states", true).requires(enabled).description(K + "picker_states.description");
        existing = s.toggle("picker_existing", true).requires(enabled).description(K + "picker_existing.description");
    }

    /** Where the picked item goes: the slot and whether it has to be put there first. */
    record Plan(int slot, boolean put) {
    }

    /** The slot for {@code item} given the hotbar (9 slots) and the selected slot. */
    static Plan plan(ItemSpec[] hotbar, int selected, ItemSpec item, boolean useExisting) {
        if (useExisting) {
            if (item.sameAs(hotbar[selected])) {
                return new Plan(selected, false);
            }
            for (int i = 0; i < 9; i++) {
                if (item.sameAs(hotbar[i])) {
                    return new Plan(i, false);
                }
            }
        }
        if (hotbar[selected].isEmpty()) {
            return new Plan(selected, true);
        }
        for (int i = 0; i < 9; i++) {
            if (hotbar[i].isEmpty()) {
                return new Plan(i, true);
            }
        }
        return new Plan(selected, true);
    }

    /** @return true if the pick was handled (Minecraft's own pick is skipped) */
    boolean pick(Building b, BlockHit hit) {
        if (!enabled.get() || !b.creative() || hit.block().isAir()) {
            return false;
        }
        ItemSpec item = b.pick(hit, states.get());
        if (item.isEmpty()) {
            return false;
        }
        ItemSpec[] hotbar = new ItemSpec[9];
        for (int i = 0; i < 9; i++) {
            hotbar[i] = b.hotbar(i);
        }
        Plan p = plan(hotbar, b.selectedSlot(), item, existing.get());
        if (p.put() && !b.setCreativeSlot(p.slot(), item)) {
            return false;
        }
        b.selectHotbar(p.slot());
        return true;
    }
}
