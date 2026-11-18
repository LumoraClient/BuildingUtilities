package dev.lumora.building;

import dev.lumora.api.building.BlockHit;
import dev.lumora.api.building.BlockInfo;
import dev.lumora.api.building.ItemSpec;
import dev.lumora.api.building.UseHandler;
import dev.lumora.api.config.SettingsGroup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildingToolsTest {
    static final ItemSpec STONE = ItemSpec.ofBlock("minecraft:stone");
    static final ItemSpec STICK = new ItemSpec("minecraft:stick", 1, Map.of(), false, "Stick");
    static final BlockInfo CHEST = FakeBuilding.block("minecraft:chest", true, true);
    static final BlockInfo DOOR = FakeBuilding.block("minecraft:oak_door", true, false);
    static final BlockInfo DIRT = FakeBuilding.block("minecraft:dirt", false, false);

    BuildingUtilitiesAddon addon;
    FakeBuilding b;

    @BeforeEach
    void setUp() {
        addon = new BuildingUtilitiesAddon();
        addon.settings(new SettingsGroup("test."));
        b = new FakeBuilding();
    }

    @Test
    void blockIdsAreNormalized() {
        assertEquals("minecraft:stone", BlockIds.normalize(" Stone "));
        assertEquals("mymod:brick", BlockIds.normalize("mymod:brick"));
        assertEquals(Set.of("minecraft:chest", "minecraft:oak_door"), BlockIds.list("chest, oak_door;; chest"));
        assertTrue(BlockIds.list("  ").isEmpty());
    }

    @Test
    void interactionControlPlacesNextToFunctionalBlocksOnlyWhileOn() {
        InteractionControl ic = addon.interaction;
        assertEquals(UseHandler.Decision.NORMAL, ic.decide(FakeBuilding.hit(CHEST), STONE, true), "off until the key");
        ic.toggle();
        assertEquals(UseHandler.Decision.AS_SNEAKING, ic.decide(FakeBuilding.hit(CHEST), STONE, true));
        assertEquals(UseHandler.Decision.NORMAL, ic.decide(FakeBuilding.hit(DIRT), STONE, true), "not a functional block");
        assertEquals(UseHandler.Decision.NORMAL, ic.decide(FakeBuilding.hit(CHEST), STICK, true), "no block in the hand");
        assertEquals(UseHandler.Decision.NORMAL, ic.decide(FakeBuilding.hit(CHEST), ItemSpec.EMPTY, true));
        assertEquals(UseHandler.Decision.NORMAL, ic.decide(FakeBuilding.hit(CHEST), STONE, false), "creative only");
        ic.held.decode("items");
        assertEquals(UseHandler.Decision.AS_SNEAKING, ic.decide(FakeBuilding.hit(CHEST), STICK, true));
        ic.blocks.decode("oak_door");
        assertEquals(UseHandler.Decision.NORMAL, ic.decide(FakeBuilding.hit(CHEST), STONE, true), "not in the list");
        assertEquals(UseHandler.Decision.AS_SNEAKING, ic.decide(FakeBuilding.hit(DOOR), STONE, true));
        ic.enabled.set(false);
        assertEquals(UseHandler.Decision.NORMAL, ic.decide(FakeBuilding.hit(DOOR), STONE, true), "switched off in the settings");
    }

    @Test
    void pickerUsesAnExistingSlotOrAnEmptyOneOrTheSelected() {
        ItemSpec[] bar = new ItemSpec[9];
        java.util.Arrays.fill(bar, STONE);
        bar[4] = ItemSpec.ofBlock("minecraft:dirt");
        assertEquals(new BlockPicker.Plan(4, false), BlockPicker.plan(bar, 0, ItemSpec.ofBlock("minecraft:dirt"), true));
        assertEquals(new BlockPicker.Plan(0, true), BlockPicker.plan(bar, 0, ItemSpec.ofBlock("minecraft:dirt"), false));
        bar[6] = ItemSpec.EMPTY;
        assertEquals(new BlockPicker.Plan(6, true), BlockPicker.plan(bar, 0, ItemSpec.ofBlock("minecraft:glass"), true));
        bar[0] = ItemSpec.EMPTY;
        assertEquals(new BlockPicker.Plan(0, true), BlockPicker.plan(bar, 0, ItemSpec.ofBlock("minecraft:glass"), true),
                "the selected slot first when it is empty");
    }

    @Test
    void pickerTakesTheBlockWithItsStateInCreativeOnly() {
        BlockInfo stairs = new BlockInfo("minecraft:oak_stairs", Map.of("facing", "east"), Map.of(), false, false);
        BlockHit hit = FakeBuilding.hit(stairs);
        assertTrue(addon.picker.pick(b, hit));
        assertEquals(new ItemSpec("minecraft:oak_stairs", 1, Map.of("facing", "east"), true, ""), b.hotbar[0]);
        assertEquals(List.of("slot 0 minecraft:oak_stairs", "select 0"), b.log);
        b.log.clear();
        assertTrue(addon.picker.pick(b, hit));
        assertEquals(List.of("select 0"), b.log, "already in the hotbar: only selected");
        addon.picker.states.set(false);
        b.log.clear();
        b.selected = 2;
        b.hotbar[2] = STONE;
        assertTrue(addon.picker.pick(b, hit));
        assertEquals(List.of("slot 1 minecraft:oak_stairs", "select 1"), b.log, "without state it is another item");
        b.creative = false;
        assertFalse(addon.picker.pick(b, hit), "outside creative Minecraft picks itself");
        b.creative = true;
        assertFalse(addon.picker.pick(b, FakeBuilding.hit(BlockInfo.AIR)));
    }

    @Test
    void fastClickHandsItsDelaysOverOnlyInCreativeAndOnlyOnChange() {
        FastClick f = addon.fast;
        f.apply(b);
        assertEquals(List.of("useDelay -1", "breakDelay -1"), b.log, "off: Minecraft's own delays");
        f.place.set(true);
        f.placeDelay.set(0);
        f.apply(b);
        f.apply(b);
        assertEquals(0, b.useDelay);
        assertEquals(List.of("useDelay -1", "breakDelay -1", "useDelay 0"), b.log, "handed over once");
        f.breaking.set(true);
        f.breakDelay.set(2);
        f.apply(b);
        assertEquals(2, b.breakDelay);
        b.creative = false;
        f.apply(b);
        assertEquals(-1, b.useDelay, "survival: Minecraft's own again");
        assertEquals(-1, b.breakDelay);
    }

    @Test
    void replaceRulesAreParsed() {
        assertEquals(Map.of("minecraft:stone", "minecraft:andesite", "minecraft:dirt", "minecraft:grass_block"),
                BlockReplacer.parseRules("stone > andesite, dirt->grass_block, broken, x > x"));
        assertTrue(BlockReplacer.parseRules("").isEmpty());
    }

    @Test
    void replacerDefaultTurnsTheBlockIntoTheHeldOne() {
        BlockReplacer r = addon.replacer;
        b.hotbar[0] = STONE;
        assertEquals(UseHandler.Decision.NORMAL, r.onUse(b, FakeBuilding.hit(DIRT), STONE), "off until the key");
        r.toggle();
        assertEquals(UseHandler.Decision.CANCEL, r.onUse(b, FakeBuilding.hit(DIRT), STONE));
        assertEquals(List.of("break minecraft:dirt", "place minecraft:stone"), b.log);
        b.log.clear();
        assertEquals(UseHandler.Decision.NORMAL, r.onUse(b, FakeBuilding.hit(CHEST), STONE), "contents are protected");
        assertEquals(UseHandler.Decision.NORMAL, r.onUse(b, FakeBuilding.hit(DIRT), STICK), "no block in the hand");
        assertEquals(UseHandler.Decision.NORMAL, r.onUse(b, FakeBuilding.hit(FakeBuilding.block("minecraft:stone", false, false)), STONE),
                "already that block");
        assertTrue(b.log.isEmpty());
        r.protect.set(false);
        assertEquals(UseHandler.Decision.CANCEL, r.onUse(b, FakeBuilding.hit(CHEST), STONE));
        b.creative = false;
        assertEquals(UseHandler.Decision.NORMAL, r.onUse(b, FakeBuilding.hit(DIRT), STONE), "creative only");
    }

    @Test
    void replacerReplaceUsesTheRulesAndPutsTheHeldItemBack() {
        BlockReplacer r = addon.replacer;
        r.toggle();
        r.mode.decode("replace");
        r.rules.decode("dirt > grass_block");
        b.hotbar[0] = STICK;
        assertEquals(UseHandler.Decision.CANCEL, r.onUse(b, FakeBuilding.hit(DIRT), STICK));
        assertEquals(List.of("slot 0 minecraft:grass_block", "break minecraft:dirt", "place minecraft:grass_block",
                "slot 0 minecraft:stick"), b.log);
        assertEquals(STICK, b.hotbar[0]);
        b.log.clear();
        assertEquals(UseHandler.Decision.NORMAL, r.onUse(b, FakeBuilding.hit(FakeBuilding.block("minecraft:glass", false, false)), STICK),
                "no rule: placed as usual");
        assertNull(r.replacement(FakeBuilding.hit(FakeBuilding.block("minecraft:glass", false, false)), STONE));
    }

    @Test
    void leavingCreativeSwitchesTheToolsOff() {
        addon.interaction.toggle();
        addon.replacer.toggle();
        addon.fast.place.set(true);
        addon.tick(b);
        assertTrue(addon.interaction.on());
        assertTrue(addon.replacer.on());
        b.creative = false;
        addon.tick(b);
        assertFalse(addon.interaction.on());
        assertFalse(addon.replacer.on());
        assertEquals(-1, b.useDelay);
    }
}
