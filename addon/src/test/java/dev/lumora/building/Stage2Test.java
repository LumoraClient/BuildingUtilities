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
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Stage 2: Tinker, Hotbar Pool with gradient, Color Picker, putting items into the hotbar. */
class Stage2Test {
    static final ItemSpec RED = ItemSpec.ofBlock("minecraft:red_wool");
    static final ItemSpec ORANGE = ItemSpec.ofBlock("minecraft:orange_wool");
    static final ItemSpec YELLOW = ItemSpec.ofBlock("minecraft:yellow_wool");
    static final BlockInfo DOOR = new BlockInfo("minecraft:oak_door",
            Map.of("facing", "north", "half", "lower", "open", "false", "hinge", "left", "powered", "false"),
            Map.of("facing", List.of("north", "south", "west", "east"), "half", List.of("upper", "lower"),
                    "open", List.of("true", "false"), "hinge", List.of("left", "right"), "powered", List.of("true", "false")),
            true, false);
    static final BlockInfo STAIRS = new BlockInfo("minecraft:oak_stairs", Map.of("facing", "north", "half", "bottom"),
            Map.of("facing", List.of("north", "south", "west", "east"), "half", List.of("top", "bottom")), false, false);

    BuildingUtilitiesAddon addon;
    FakeBuilding b;

    @BeforeEach
    void setUp() {
        addon = new BuildingUtilitiesAddon();
        addon.settings(new SettingsGroup("test."));
        b = new FakeBuilding();
    }

    // --- Tinker

    @Test
    void tinkerOffersTheStatesButNotTheOtherHalf() {
        assertEquals(List.of("facing", "hinge", "open", "powered"), List.copyOf(Tinker.editable(DOOR).keySet()));
        assertEquals(List.of("facing", "half"), List.copyOf(Tinker.editable(STAIRS).keySet()), "stairs top/bottom is a real state");
        assertEquals("south", Tinker.cycle(List.of("north", "south", "west", "east"), "north", 1));
        assertEquals("east", Tinker.cycle(List.of("north", "south", "west", "east"), "north", -1));
    }

    @Test
    void tinkerOpensOnlyWithAnEmptyHandInCreativeWhileOn() {
        BlockHit hit = FakeBuilding.hit(STAIRS);
        assertFalse(addon.tinker.opens(hit, ItemSpec.EMPTY, true), "off until the key");
        addon.tinker.toggle();
        assertTrue(addon.tinker.opens(hit, ItemSpec.EMPTY, true));
        assertFalse(addon.tinker.opens(hit, RED, true), "the hand must be empty");
        assertFalse(addon.tinker.opens(hit, ItemSpec.EMPTY, false));
        assertEquals(UseHandler.Decision.CANCEL, addon.onUse(b, hit, ItemSpec.EMPTY), "the click opens the window instead");
    }

    @Test
    void tinkerReplacesTheBlockWithTheNewStatesAndEmptiesTheHandAgain() {
        BlockHit hit = FakeBuilding.hit(STAIRS);
        assertTrue(Tinker.apply(b, hit, Map.of("facing", "east", "half", "top")));
        assertEquals(List.of("slot 0 minecraft:oak_stairs", "break minecraft:oak_stairs", "place minecraft:oak_stairs", "slot 0 empty"), b.log);
        b.log.clear();
        assertTrue(Tinker.apply(b, hit, STAIRS.properties()), "nothing changed: nothing to do");
        assertTrue(b.log.isEmpty());
        BlockInfo chest = new BlockInfo("minecraft:chest", Map.of("facing", "north"), Map.of("facing", List.of("north", "south")), true, true);
        assertFalse(Tinker.apply(b, FakeBuilding.hit(chest), Map.of("facing", "south")), "contents are locked");
        b.creative = false;
        assertFalse(Tinker.apply(b, hit, Map.of("facing", "east", "half", "top")));
    }

    // --- Hotbar Pool

    @Test
    void poolSlotsAndWeightsAreStored() {
        HotbarPool p = addon.pool;
        assertTrue(p.included(4));
        p.setIncluded(4, false);
        assertFalse(p.included(4));
        assertEquals("111101111", p.included.get());
        p.setWeight(2, 50);
        assertEquals(50, p.weight(2));
        assertEquals(10, p.weight(3));
        p.setWeight(1, 500);
        assertEquals(100, p.weight(1), "at most 100");
        p.reset();
        assertEquals(10, p.weight(2));
        assertTrue(p.included(4));
        assertArrayEquals(new int[]{-961, -60, -199}, HotbarPool.point("-961 -60 -199"));
        assertNull(HotbarPool.point("1 2"));
        assertEquals("1 2 3", HotbarPool.text(new int[]{1, 2, 3}));
    }

    @Test
    void poolSharesCountOnlyIncludedBlocks() {
        HotbarPool p = addon.pool;
        ItemSpec[] bar = {RED, ORANGE, YELLOW, ItemSpec.EMPTY, BuildingToolsTest.STICK, ItemSpec.EMPTY, ItemSpec.EMPTY, ItemSpec.EMPTY, ItemSpec.EMPTY};
        assertEquals(List.of(0, 1, 2), p.candidates(bar), "empty slots and items that are not blocks never take part");
        p.setWeight(0, 20);
        assertEquals(50.0, p.effective(bar, 0), 1e-9);
        assertEquals(25.0, p.effective(bar, 1), 1e-9);
        assertEquals(0.0, p.effective(bar, 4), 1e-9);
        p.setIncluded(1, false);
        assertEquals(20 * 100.0 / 30, p.effective(bar, 0), 1e-9);
    }

    @Test
    void poolPicksByWeight() {
        HotbarPool p = new HotbarPool(new SettingsGroup("p."), new Random(7));
        ItemSpec[] bar = {RED, ORANGE, ItemSpec.EMPTY, ItemSpec.EMPTY, ItemSpec.EMPTY, ItemSpec.EMPTY, ItemSpec.EMPTY, ItemSpec.EMPTY, ItemSpec.EMPTY};
        p.setWeight(0, 90);
        p.setWeight(1, 10);
        int red = 0;
        for (int i = 0; i < 10000; i++) {
            if (p.choose(bar, null) == 0) {
                red++;
            }
        }
        assertTrue(red > 8700 && red < 9300, "about 90 % red: " + red);
        assertEquals(-1, p.choose(new ItemSpec[]{ItemSpec.EMPTY, ItemSpec.EMPTY, ItemSpec.EMPTY, ItemSpec.EMPTY,
                ItemSpec.EMPTY, ItemSpec.EMPTY, ItemSpec.EMPTY, ItemSpec.EMPTY, ItemSpec.EMPTY}, null));
    }

    @Test
    void gradientAxesFollowTheModeAndThePoints() {
        int[] s = {0, 0, 0};
        int[] e = {20, 5, 10};
        assertArrayEquals(new boolean[]{true, false, false}, HotbarPool.axes("1d", s, e), "1D: the axis that differs most");
        assertArrayEquals(new boolean[]{true, false, true}, HotbarPool.axes("2d", s, e), "2D: the smallest is ignored");
        assertArrayEquals(new boolean[]{true, true, true}, HotbarPool.axes("3d", s, e));
        assertNull(HotbarPool.axes("3d", s, new int[]{20, 0, 10}), "3D needs a difference on all three axes");
        assertNull(HotbarPool.axes("off", s, e));
        assertNull(HotbarPool.axes("1d", null, e));
        boolean[] x = HotbarPool.axes("1d", s, e);
        assertEquals(0.0, HotbarPool.along(new int[]{-5, 3, 3}, s, e, x), 1e-9);
        assertEquals(0.5, HotbarPool.along(new int[]{10, 99, -4}, s, e, x), 1e-9, "only X counts in 1D");
        assertEquals(1.0, HotbarPool.along(new int[]{40, 0, 0}, s, e, x), 1e-9);
    }

    @Test
    void gradientFadesFromTheFirstToTheLastBlock() {
        HotbarPool p = new HotbarPool(new SettingsGroup("p."), new Random(1));
        ItemSpec[] bar = {RED, ORANGE, YELLOW, ItemSpec.EMPTY, ItemSpec.EMPTY, ItemSpec.EMPTY, ItemSpec.EMPTY, ItemSpec.EMPTY, ItemSpec.EMPTY};
        p.gradient.decode("1d");
        p.start.set("0 64 0");
        p.end.set("30 64 0");
        assertEquals(0, p.choose(bar, new int[]{1, 64, 0}));
        assertEquals(1, p.choose(bar, new int[]{15, 64, 0}));
        assertEquals(2, p.choose(bar, new int[]{29, 64, 0}));
        p.setWeight(0, 80); // red owns most of the line now
        assertEquals(0, p.choose(bar, new int[]{15, 64, 0}));
        p.transition.set(100);
        boolean mixed = false;
        for (int i = 0; i < 200; i++) {
            mixed |= p.choose(bar, new int[]{24, 64, 0}) != 0;
        }
        assertTrue(mixed, "with transition the neighbours mix near the border");
    }

    @Test
    void thePoolSelectsTheSlotBeforeTheClick() {
        addon.pool.toggle();
        b.hotbar[0] = RED;
        b.hotbar[1] = ORANGE;
        addon.pool.setIncluded(0, false);
        BlockHit hit = FakeBuilding.hit(FakeBuilding.block("minecraft:stone", false, false));
        assertEquals(UseHandler.Decision.NORMAL, addon.onUse(b, hit, RED), "Minecraft places, with the chosen slot");
        assertEquals(1, b.selected);
        assertArrayEquals(new int[]{3, 65, 5}, HotbarPool.placedAt(hit), "on top of the clicked block");
        b.creative = false;
        addon.tick(b);
        assertTrue(addon.pool.on(), "the pool also works outside creative mode");
        b.selected = 0;
        assertEquals(UseHandler.Decision.NORMAL, addon.onUse(b, hit, RED));
        assertEquals(1, b.selected, "survival: the slot is chosen as well");
    }

    // --- Color Picker

    @Test
    void colorDistanceAndCategories() {
        assertEquals(0.0, ColorPicker.distance(0x336699, 0x336699), 1e-9);
        assertTrue(ColorPicker.distance(0x000000, 0xFFFFFF) > 700);
        assertTrue(ColorPicker.distance(0xFF0000, 0xEE1111) < ColorPicker.distance(0xFF0000, 0x00FF00));
        assertEquals("concrete", ColorPicker.category("minecraft:red_concrete"));
        assertEquals("concrete", ColorPicker.category("minecraft:red_concrete_powder"));
        assertEquals("wool", ColorPicker.category("minecraft:red_wool"));
        assertEquals("terracotta", ColorPicker.category("minecraft:red_glazed_terracotta"));
        assertEquals("other", ColorPicker.category("minecraft:stone"));
    }

    @Test
    void similarBlocksAreNearestFirstAndFiltered() {
        b.colors.put("minecraft:red_wool", 0xFFA02722);
        b.colors.put("minecraft:red_concrete", 0xFF8E2121);
        b.colors.put("minecraft:lime_wool", 0xFF70B91A);
        b.colors.put("minecraft:red_stained_glass", 0x80993333);
        ColorPicker c = addon.color;
        var all = c.colors(b);
        assertEquals(4, all.size());
        var near = c.similar(all, 0xA02722, "all", 20, false, 0);
        assertEquals(List.of("minecraft:red_wool", "minecraft:red_concrete"), near.stream().map(m -> m.entry().id()).toList());
        assertEquals(List.of("minecraft:red_concrete"), c.similar(all, 0xA02722, "concrete", 20, false, 0).stream().map(m -> m.entry().id()).toList());
        assertEquals(3, c.similar(all, 0xA02722, "all", 30, true, 0).size(), "with translucent the glass counts too");
        assertTrue(c.similar(all, 0xA02722, "all", 0, false, 0).size() == 1, "0 %: only the same colour");
    }

    @Test
    void theFiltersKeepOnlyBlocksWithAllChosenTraits() {
        b.colors.put("minecraft:red_wool", 0xFFA02722);
        b.colors.put("minecraft:red_carpet", 0xFFA02722);
        b.colors.put("minecraft:red_mushroom_block", 0xFFA02722);
        b.traits.put("minecraft:red_wool", new dev.lumora.api.building.BlockTraits(true, true, true, true));
        b.traits.put("minecraft:red_carpet", new dev.lumora.api.building.BlockTraits(false, true, false, true));
        b.traits.put("minecraft:red_mushroom_block", new dev.lumora.api.building.BlockTraits(true, true, true, false));
        ColorPicker c = addon.color;
        var all = c.colors(b);
        assertEquals(0, c.filterBits());
        assertEquals(3, c.similar(all, 0xA02722, "all", 10, false, c.filterBits()).size());
        c.toggleFilter(0);
        assertEquals("f", c.filters.get(), "stored as letters");
        assertEquals(List.of("minecraft:red_mushroom_block", "minecraft:red_wool"),
                c.similar(all, 0xA02722, "all", 10, false, c.filterBits()).stream().map(m -> m.entry().id()).toList(), "F: full cubes");
        c.toggleFilter(3);
        assertEquals("ft", c.filters.get());
        assertEquals(List.of("minecraft:red_wool"),
                c.similar(all, 0xA02722, "all", 10, false, c.filterBits()).stream().map(m -> m.entry().id()).toList(), "F and T");
        c.toggleFilter(0);
        assertEquals("t", c.filters.get());
    }

    @Test
    void givingABlockUsesAnExistingSlotFirstAndNeedsCreative() {
        b.hotbar[3] = RED;
        assertTrue(BuildingUtilitiesAddon.giveToHotbar(b, RED));
        assertEquals(3, b.selected);
        assertEquals(List.of("select 3"), b.log);
        b.log.clear();
        assertTrue(BuildingUtilitiesAddon.giveToHotbar(b, YELLOW));
        assertEquals(List.of("slot 0 minecraft:yellow_wool", "select 0"), b.log);
        b.creative = false;
        assertFalse(BuildingUtilitiesAddon.giveToHotbar(b, ORANGE));
    }

    @Test
    void hsvAndHex() {
        assertEquals("#b17097", Ui.hex(0xB17097));
        float[] hsv = Ui.hsv(0xB17097);
        assertEquals(324.0, hsv[0], 0.2);
        assertEquals(36.7, hsv[1], 0.2);
        assertEquals(69.4, hsv[2], 0.2);
    }
}
