package dev.lumora.building;

import dev.lumora.api.building.BlockHit;
import dev.lumora.api.building.ItemSpec;
import dev.lumora.api.building.UseHandler;
import dev.lumora.api.config.BooleanSetting;
import dev.lumora.api.config.ChoiceSetting;
import dev.lumora.api.config.SettingsGroup;
import dev.lumora.api.config.TextSetting;

import java.util.Set;

/**
 * Interaction Control: while switched on with its key (G), a right-click on a functional block (door, chest, lever,
 * crafting table …) does not use the block but places the held block next to it, as if the player held sneak. With a
 * block list only those blocks are skipped; empty = every functional block.
 */
final class InteractionControl {
    static final String K = BuildingUtilitiesAddon.ID + ".setting.";

    final BooleanSetting enabled;
    final ChoiceSetting held;
    final TextSetting blocks;
    /** Switched on with the key; off again outside creative mode. */
    boolean active;
    private String blocksText;
    private Set<String> blockSet = Set.of();

    InteractionControl(SettingsGroup s) {
        enabled = s.toggle("interaction", true).section(K + "section.interaction").description(K + "interaction.description");
        held = s.selection("interaction_held", "blocks", "blocks", "items").requires(enabled)
                .description(K + "interaction_held.description");
        blocks = s.text("interaction_blocks", "", 512).requires(enabled).description(K + "interaction_blocks.description");
    }

    boolean on() {
        return enabled.get() && active;
    }

    /** Switches it on or off (the key); returns the new state. */
    boolean toggle() {
        active = !active;
        return active;
    }

    private Set<String> blockSet() {
        String t = blocks.get();
        if (!t.equals(blocksText)) {
            blocksText = t;
            blockSet = BlockIds.list(t);
        }
        return blockSet;
    }

    UseHandler.Decision decide(BlockHit hit, ItemSpec item, boolean creative) {
        if (!on() || !creative || !hit.block().interactive() || item.isEmpty()) {
            return UseHandler.Decision.NORMAL;
        }
        if ("blocks".equals(held.get()) && !item.block()) {
            return UseHandler.Decision.NORMAL;
        }
        Set<String> only = blockSet();
        if (!only.isEmpty() && !only.contains(hit.block().id())) {
            return UseHandler.Decision.NORMAL;
        }
        return UseHandler.Decision.AS_SNEAKING;
    }
}
