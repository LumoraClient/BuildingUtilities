package dev.lumora.building;

import dev.lumora.api.building.BlockHit;
import dev.lumora.api.building.Building;
import dev.lumora.api.building.ItemSpec;
import dev.lumora.api.building.UseHandler;
import dev.lumora.api.config.BooleanSetting;
import dev.lumora.api.config.ChoiceSetting;
import dev.lumora.api.config.SettingsGroup;
import dev.lumora.api.config.TextSetting;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Block Replacer, switched on with its key. A right-click no longer places next to the block but replaces it:
 * <ul>
 *     <li>DEFAULT: the block under the crosshair becomes the block in the main hand.</li>
 *     <li>REPLACE: rules {@code stone > andesite, dirt > grass_block}; a block with a rule becomes its replacement,
 *     other blocks are placed against as usual.</li>
 * </ul>
 * Replacing is breaking the block and placing the new one in its place, the same two actions a player in creative mode
 * would do. Blocks with contents (chests …) are protected unless that is switched off. Creative mode only.
 */
final class BlockReplacer {
    static final String K = BuildingUtilitiesAddon.ID + ".setting.";

    final BooleanSetting enabled;
    final ChoiceSetting mode;
    final TextSetting rules;
    final BooleanSetting protect;
    /** Switched on with the key; off again outside creative mode. */
    boolean active;
    private String rulesText;
    private Map<String, String> ruleMap = Map.of();

    BlockReplacer(SettingsGroup s) {
        enabled = s.toggle("replacer", true).section(K + "section.replacer").description(K + "replacer.description");
        mode = s.selection("replacer_mode", "default", "default", "replace").requires(enabled)
                .description(K + "replacer_mode.description");
        rules = s.text("replacer_rules", "", 512).requires(enabled).description(K + "replacer_rules.description");
        protect = s.toggle("replacer_protect", true).requires(enabled).description(K + "replacer_protect.description");
    }

    boolean on() {
        return enabled.get() && active;
    }

    boolean toggle() {
        active = !active;
        return active;
    }

    /** {@code "stone > andesite, oak_planks>spruce_planks"} → {minecraft:stone=minecraft:andesite, …}; broken parts skipped. */
    static Map<String, String> parseRules(String text) {
        Map<String, String> out = new LinkedHashMap<>();
        if (text == null) {
            return out;
        }
        for (String part : text.split("[,;\\n]+")) {
            int arrow = part.indexOf('>');
            if (arrow < 0) {
                continue;
            }
            String from = BlockIds.normalize(part.substring(0, arrow).replace("-", ""));
            String to = BlockIds.normalize(part.substring(arrow + 1));
            if (!from.isEmpty() && !to.isEmpty() && !from.equals(to)) {
                out.put(from, to);
            }
        }
        return out;
    }

    Map<String, String> rules() {
        String t = rules.get();
        if (!t.equals(rulesText)) {
            rulesText = t;
            ruleMap = parseRules(t);
        }
        return ruleMap;
    }

    /** What to put in place of the hit block, or null to leave the click to Minecraft. */
    ItemSpec replacement(BlockHit hit, ItemSpec held) {
        if (hit.block().isAir() || (protect.get() && hit.block().container())) {
            return null;
        }
        if ("replace".equals(mode.get())) {
            String to = rules().get(hit.block().id());
            return to == null ? null : ItemSpec.ofBlock(to);
        }
        if (held.isEmpty() || !held.block() || held.id().equals(hit.block().id()) && held.blockState().isEmpty()) {
            return null;
        }
        return held;
    }

    UseHandler.Decision onUse(Building b, BlockHit hit, ItemSpec held) {
        if (!on() || !b.creative()) {
            return UseHandler.Decision.NORMAL;
        }
        ItemSpec with = replacement(hit, held);
        if (with == null) {
            return UseHandler.Decision.NORMAL;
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
