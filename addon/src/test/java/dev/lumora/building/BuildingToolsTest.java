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
    void theShapeSwapKeepsTheShapeAndTakesTheMaterial() {
        Set<String> items = Set.of("minecraft:cobblestone_wall", "minecraft:diorite_wall", "minecraft:diorite_slab",
                "minecraft:stone_slab", "minecraft:oak_fence", "minecraft:spruce_fence", "minecraft:stone_brick_wall",
                "minecraft:quartz_stairs", "minecraft:red_stained_glass_pane", "minecraft:glass_pane", "minecraft:white_carpet",
                "minecraft:red_carpet", "minecraft:brick_wall");
        assertEquals("minecraft:diorite_wall", BlockReplacer.swap("minecraft:cobblestone_wall", "minecraft:diorite", items::contains));
        assertEquals("minecraft:stone_slab", BlockReplacer.swap("minecraft:diorite_slab", "minecraft:stone", items::contains));
        assertEquals("minecraft:oak_fence", BlockReplacer.swap("minecraft:spruce_fence", "minecraft:oak_planks", items::contains));
        assertEquals("minecraft:oak_fence", BlockReplacer.swap("minecraft:spruce_fence", "minecraft:stripped_oak_log", items::contains));
        assertEquals("minecraft:stone_brick_wall", BlockReplacer.swap("minecraft:diorite_wall", "minecraft:stone_bricks", items::contains));
        assertEquals("minecraft:brick_wall", BlockReplacer.swap("minecraft:diorite_wall", "minecraft:bricks", items::contains));
        assertEquals("minecraft:quartz_stairs", BlockReplacer.swap("minecraft:oak_stairs", "minecraft:quartz_block", items::contains));
        assertEquals("minecraft:red_stained_glass_pane", BlockReplacer.swap("minecraft:glass_pane", "minecraft:red_stained_glass", items::contains));
        assertEquals("minecraft:glass_pane", BlockReplacer.swap("minecraft:red_stained_glass_pane", "minecraft:glass", items::contains));
        assertEquals("minecraft:red_carpet", BlockReplacer.swap("minecraft:white_carpet", "minecraft:red_wool", items::contains));
        assertEquals("minecraft:diorite_wall", BlockReplacer.swap("minecraft:cobblestone_wall", "minecraft:diorite_slab", items::contains),
                "a shaped block in the hand counts by its material");
        assertNull(BlockReplacer.swap("minecraft:cobblestone_wall", "minecraft:dirt", items::contains), "no dirt wall");
        assertNull(BlockReplacer.swap("minecraft:stone", "minecraft:diorite", items::contains), "a full block has no shape");
    }

    @Test
    void replacerReplaceSwapsTheMaterialKeepsTheStatesAndPutsTheHeldItemBack() {
        BlockReplacer r = addon.replacer;
        r.toggle();
        r.mode.decode("replace");
        b.items.addAll(List.of("minecraft:cobblestone_wall", "minecraft:diorite_wall", "minecraft:stone_stairs", "minecraft:diorite_stairs"));
        ItemSpec diorite = ItemSpec.ofBlock("minecraft:diorite");
        b.hotbar[0] = diorite;
        BlockInfo stairs = new BlockInfo("minecraft:stone_stairs", Map.of("facing", "east", "half", "top", "waterlogged", "true"),
                Map.of("facing", List.of("north", "east", "south", "west"), "half", List.of("top", "bottom"),
                        "waterlogged", List.of("true", "false")), false, false);
        BlockHit side = new BlockHit(3, 64, 5, "north", 3.5, 64.5, 5.0, stairs);
        ItemSpec with = r.replacement(side, diorite, b.items::contains);
        assertEquals("minecraft:diorite_stairs", with.id());
        assertEquals(Map.of("facing", "east", "half", "top"), with.blockState(), "from the side: rotation and half stay, no water");
        assertEquals(UseHandler.Decision.CANCEL, r.onUse(b, FakeBuilding.hit(FakeBuilding.block("minecraft:cobblestone_wall", false, false)), diorite));
        assertEquals(List.of("slot 0 minecraft:diorite_wall", "break minecraft:cobblestone_wall", "place minecraft:diorite_wall",
                "slot 0 minecraft:diorite"), b.log);
        assertEquals(diorite, b.hotbar[0], "the held block is put back");
        b.log.clear();
        assertEquals(UseHandler.Decision.CANCEL, r.onUse(b, FakeBuilding.hit(FakeBuilding.block("minecraft:diorite_wall", false, false)), diorite),
                "already a diorite wall: nothing happens");
        assertTrue(b.log.isEmpty());
        assertEquals(UseHandler.Decision.CANCEL, r.onUse(b, FakeBuilding.hit(FakeBuilding.block("minecraft:dirt", false, false)), diorite),
                "no shape: becomes the held block");
        assertEquals(List.of("break minecraft:dirt", "place minecraft:diorite"), b.log);
        assertNull(r.replacement(FakeBuilding.hit(DIRT), STICK, b.items::contains), "no block in the hand: placed as usual");
    }

    @Test
    void fencesAndWallsStandInForEachOther() {
        Set<String> items = Set.of("minecraft:oak_fence", "minecraft:nether_brick_fence", "minecraft:nether_brick_wall",
                "minecraft:diorite_wall", "minecraft:stone_brick_wall", "minecraft:oak_fence_gate");
        assertEquals("minecraft:diorite_wall", BlockReplacer.swap("minecraft:oak_fence", "minecraft:diorite", items::contains));
        assertEquals("minecraft:stone_brick_wall", BlockReplacer.swap("minecraft:oak_fence", "minecraft:stone_bricks", items::contains));
        assertEquals("minecraft:oak_fence", BlockReplacer.swap("minecraft:diorite_wall", "minecraft:oak_planks", items::contains));
        assertEquals("minecraft:oak_fence", BlockReplacer.swap("minecraft:diorite_wall", "minecraft:oak_log", items::contains));
        assertEquals("minecraft:nether_brick_fence", BlockReplacer.swap("minecraft:oak_fence", "minecraft:nether_bricks", items::contains),
                "both exist: the shape stays");
        assertEquals("minecraft:nether_brick_wall", BlockReplacer.swap("minecraft:diorite_wall", "minecraft:nether_bricks", items::contains),
                "both exist: the shape stays");
        assertNull(BlockReplacer.swap("minecraft:oak_fence", "minecraft:dirt", items::contains), "neither exists");
        assertNull(BlockReplacer.swap("minecraft:diorite_wall", "minecraft:dirt", items::contains), "neither exists");
        assertNull(BlockReplacer.swap("minecraft:oak_fence_gate", "minecraft:diorite", items::contains), "gates have no stand-in");

        BlockReplacer r = addon.replacer;
        r.mode.decode("replace");
        BlockInfo fence = new BlockInfo("minecraft:oak_fence", Map.of("north", "true", "waterlogged", "false"),
                Map.of("north", List.of("true", "false"), "waterlogged", List.of("true", "false")), false, false);
        ItemSpec wall = r.replacement(FakeBuilding.hit(fence), ItemSpec.ofBlock("minecraft:diorite"), items::contains);
        assertEquals("minecraft:diorite_wall", wall.id());
        assertTrue(wall.blockState().isEmpty(), "Minecraft connects the wall itself");
        ItemSpec dirt = ItemSpec.ofBlock("minecraft:dirt");
        assertEquals(dirt, r.replacement(FakeBuilding.hit(fence), dirt, items::contains), "neither exists: the held block");
        r.mode.decode("default");
        ItemSpec diorite = ItemSpec.ofBlock("minecraft:diorite");
        assertEquals(diorite, r.replacement(FakeBuilding.hit(fence), diorite, items::contains), "DEFAULT is unchanged");
    }

    @Test
    void shelvesChangeTheirWoodAndKeepTheirStates() {
        List<String> woods = List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry",
                "pale_oak", "bamboo", "crimson", "warped", "poplar");
        Set<String> items = new java.util.HashSet<>();
        woods.forEach(w -> items.add("minecraft:" + w + "_shelf"));
        for (String w : woods) {
            for (String held : List.of(w + "_planks", w + "_shelf", w + "_slab", w + "_log", "stripped_" + w + "_wood")) {
                assertEquals("minecraft:" + w + "_shelf", BlockReplacer.swap("minecraft:oak_shelf", "minecraft:" + held, items::contains), held);
            }
        }
        assertEquals("minecraft:crimson_shelf", BlockReplacer.swap("minecraft:oak_shelf", "minecraft:crimson_stem", items::contains));
        assertEquals("minecraft:warped_shelf", BlockReplacer.swap("minecraft:oak_shelf", "minecraft:stripped_warped_hyphae", items::contains));
        assertEquals("minecraft:bamboo_shelf", BlockReplacer.swap("minecraft:oak_shelf", "minecraft:stripped_bamboo_block", items::contains));
        assertEquals("", BlockReplacer.shape("minecraft:bookshelf"), "bookshelves are full blocks");
        assertEquals("", BlockReplacer.shape("minecraft:chiseled_bookshelf"), "bookshelves are full blocks");

        BlockReplacer r = addon.replacer;
        BlockInfo oak = new BlockInfo("minecraft:oak_shelf",
                Map.of("facing", "east", "powered", "true", "side_chain", "center", "waterlogged", "false"),
                Map.of("facing", List.of("north", "south", "west", "east"), "powered", List.of("true", "false"),
                        "side_chain", List.of("unconnected", "right", "center", "left"), "waterlogged", List.of("true", "false")), true, true);
        BlockHit hit = FakeBuilding.hit(oak);
        ItemSpec birch = ItemSpec.ofBlock("minecraft:birch_planks");
        assertNull(r.replacement(hit, birch, items::contains), "DEFAULT: contents are protected");
        r.mode.decode("replace");
        ItemSpec shelf = r.replacement(hit, birch, items::contains);
        assertEquals("minecraft:birch_shelf", shelf.id(), "the wood changes although contents are protected");
        assertEquals(Map.of("facing", "east", "powered", "true", "side_chain", "center"), shelf.blockState());
        assertTrue(r.replacement(hit, ItemSpec.ofBlock("minecraft:oak_planks"), items::contains).isEmpty(), "already oak");
        assertNull(r.replacement(hit, STONE, items::contains), "no stone shelf: stays protected");
        r.protect.set(false);
        assertEquals(STONE, r.replacement(hit, STONE, items::contains), "unprotected: the held block");
    }

    private static BlockInfo door(String half) {
        return new BlockInfo("minecraft:oak_door", Map.of("facing", "east", "half", half, "hinge", "right", "open", "true", "powered", "false"),
                Map.of("half", List.of("upper", "lower"), "open", List.of("true", "false")), true, false);
    }

    @Test
    void doorsAreReplacedAsAWholeFromEitherHalf() {
        BlockReplacer r = addon.replacer;
        r.toggle();
        r.mode.decode("replace");
        b.items.addAll(List.of("minecraft:oak_door", "minecraft:birch_door", "minecraft:iron_door", "minecraft:waxed_copper_door"));
        b.world.put(List.of(3, 64, 5), door("lower"));
        b.world.put(List.of(3, 65, 5), door("upper"));
        ItemSpec birch = ItemSpec.ofBlock("minecraft:birch_planks");
        for (BlockHit hit : List.of(new BlockHit(3, 65, 5, "west", 3.0, 65.7, 5.5, door("upper")),
                new BlockHit(3, 64, 5, "west", 3.0, 64.7, 5.5, door("lower")))) {
            b.hotbar[0] = birch;
            assertEquals(UseHandler.Decision.CANCEL, r.onUse(b, hit, birch));
            assertEquals("minecraft:birch_door", b.placedItem.id());
            assertEquals(Map.of("facing", "east", "hinge", "right", "open", "true", "powered", "false"), b.placedItem.blockState());
            assertEquals(64, b.broken.y(), "the lower half");
            assertEquals(64, b.placed.y(), "the lower half");
            assertEquals(64.7, b.placed.hitY(), 1e-9);
            assertEquals(birch, b.hotbar[0]);
        }
        assertEquals("minecraft:iron_door", BlockReplacer.swap("minecraft:oak_door", "minecraft:iron_block", b.items::contains));
        assertEquals("minecraft:waxed_copper_door", BlockReplacer.swap("minecraft:oak_door", "minecraft:waxed_copper_block", b.items::contains));
        // DEFAULT with a door in the hand
        r.mode.decode("default");
        ItemSpec iron = ItemSpec.ofBlock("minecraft:iron_door");
        b.hotbar[0] = iron;
        r.onUse(b, new BlockHit(3, 65, 5, "west", 3.0, 65.7, 5.5, door("upper")), iron);
        assertEquals(64, b.placed.y());
        // another block takes the place that was hit
        b.hotbar[0] = STONE;
        r.onUse(b, new BlockHit(3, 65, 5, "west", 3.0, 65.7, 5.5, door("upper")), STONE);
        assertEquals(65, b.placed.y());
    }

    private static BlockHit sign(String id, Map<String, String> state) {
        return new BlockHit(3, 64, 5, "south", 3.5, 64.5, 5.5, new BlockInfo(id, state, Map.of(), true, true));
    }

    @Test
    void signsKeepTheirKindAndTheirStates() {
        BlockReplacer r = addon.replacer;
        r.toggle();
        b.items.addAll(List.of("minecraft:oak_sign", "minecraft:birch_sign", "minecraft:oak_hanging_sign", "minecraft:birch_hanging_sign"));
        b.traits.put("minecraft:stone", new dev.lumora.api.building.BlockTraits(true, true, true, true));
        BlockInfo stone = FakeBuilding.block("minecraft:stone", false, false);
        ItemSpec birch = ItemSpec.ofBlock("minecraft:birch_planks");
        BlockHit wall = sign("minecraft:oak_wall_sign", Map.of("facing", "south", "waterlogged", "false"));
        assertNull(r.replacement(wall, birch, b.items::contains), "DEFAULT: protected");
        r.mode.decode("replace");
        record Case(BlockHit hit, List<Integer> holder, String face, String item, Map<String, String> state) {
        }
        for (Case c : List.of(
                new Case(wall, List.of(3, 64, 4), "south", "birch_sign", Map.of("facing", "south")),
                new Case(sign("minecraft:oak_wall_sign", Map.of("facing", "west")), List.of(4, 64, 5), "west", "birch_sign", Map.of("facing", "west")),
                new Case(sign("minecraft:oak_sign", Map.of("rotation", "7")), List.of(3, 63, 5), "up", "birch_sign", Map.of("rotation", "7")),
                new Case(sign("minecraft:oak_hanging_sign", Map.of("rotation", "3", "attached", "true")), List.of(3, 65, 5), "down",
                        "birch_hanging_sign", Map.of("rotation", "3", "attached", "true")),
                new Case(sign("minecraft:oak_wall_hanging_sign", Map.of("facing", "north")), List.of(4, 64, 5), "west",
                        "birch_hanging_sign", Map.of("facing", "north")),
                new Case(sign("minecraft:oak_wall_hanging_sign", Map.of("facing", "east")), List.of(3, 64, 4), "south",
                        "birch_hanging_sign", Map.of("facing", "east")))) {
            b.world.clear();
            b.log.clear();
            b.hotbar[0] = birch;
            assertEquals(UseHandler.Decision.CANCEL, r.onUse(b, c.hit(), birch));
            assertTrue(b.log.isEmpty(), "nothing holds it: left alone");
            b.world.put(c.holder(), stone);
            r.onUse(b, c.hit(), birch);
            assertEquals("minecraft:" + c.item(), b.placedItem.id());
            assertEquals(c.state(), b.placedItem.blockState());
            assertEquals(c.hit(), b.broken);
            assertEquals(c.holder(), List.of(b.placed.x(), b.placed.y(), b.placed.z()), "clicks the block that holds it");
            assertEquals(c.face(), b.placed.face());
            assertTrue(Math.abs(b.placed.hitX() - b.placed.x() - 0.5) <= 0.5 && Math.abs(b.placed.hitY() - b.placed.y() - 0.5) <= 0.5
                    && Math.abs(b.placed.hitZ() - b.placed.z() - 0.5) <= 0.5, "the point is on that block");
        }
        // a chest behind the sign is not opened, another hanging sign above may be clicked
        b.world.clear();
        b.world.put(List.of(3, 64, 4), CHEST);
        r.onUse(b, wall, birch);
        assertEquals(wall, b.placed);
        BlockHit hanging = sign("minecraft:oak_hanging_sign", Map.of("rotation", "0", "attached", "false"));
        b.world.put(List.of(3, 65, 5), sign("minecraft:oak_wall_hanging_sign", Map.of("facing", "north")).block());
        r.onUse(b, hanging, birch);
        assertEquals(65, b.placed.y());
        // the server would not let the whole text come along
        b.wholeSigns = false;
        b.log.clear();
        int[] told = {0};
        r.signKept = () -> told[0]++;
        assertEquals(UseHandler.Decision.CANCEL, r.onUse(b, wall, birch));
        assertTrue(b.log.isEmpty(), "left alone");
        assertEquals(1, told[0]);
        r.protect.set(false);
        r.onUse(b, wall, birch);
        assertEquals("minecraft:birch_sign", b.placedItem.id(), "unprotected: replaced as far as it goes");
        assertEquals(1, told[0]);
        r.protect.set(true);
        // already that wood; no such sign
        assertTrue(r.replacement(wall, ItemSpec.ofBlock("minecraft:oak_planks"), b.items::contains).isEmpty());
        assertTrue(r.replacement(wall, ItemSpec.ofBlock("minecraft:oak_sign"), b.items::contains).isEmpty());
        assertNull(r.replacement(wall, STONE, b.items::contains), "no stone sign: stays protected");
    }

    @Test
    void stairsFollowTheFaceYouLookAt() {
        BlockReplacer r = addon.replacer;
        ItemSpec stairs = ItemSpec.ofBlock("minecraft:oak_stairs");
        BlockInfo stone = FakeBuilding.block("minecraft:stone", false, false);
        BlockHit top = new BlockHit(3, 64, 5, "up", 3.5, 65, 5.5, stone);
        BlockHit bottom = new BlockHit(3, 64, 5, "down", 3.5, 64, 5.5, stone);
        BlockHit side = new BlockHit(3, 64, 5, "east", 4, 64.5, 5.5, stone);
        // DEFAULT
        assertEquals(Map.of("half", "bottom"), r.replacement(top, stairs, id -> true).blockState(), "top: upright");
        assertEquals(Map.of("half", "top"), r.replacement(bottom, stairs, id -> true).blockState(), "underside: upside down");
        assertEquals(stairs, r.replacement(side, stairs, id -> true), "sides: as Minecraft places it");
        ItemSpec dirt = ItemSpec.ofBlock("minecraft:dirt");
        assertEquals(dirt, r.replacement(top, dirt, id -> true), "other blocks unchanged");
        BlockInfo upsideDown = new BlockInfo("minecraft:oak_stairs", Map.of("facing", "north", "half", "top"),
                Map.of("facing", List.of("north", "south"), "half", List.of("top", "bottom")), false, false);
        BlockInfo upright = new BlockInfo("minecraft:oak_stairs", Map.of("facing", "north", "half", "bottom"),
                Map.of("facing", List.of("north", "south"), "half", List.of("top", "bottom")), false, false);
        assertEquals("bottom", r.replacement(new BlockHit(3, 64, 5, "up", 3.5, 65, 5.5, upsideDown), stairs, id -> true)
                .blockState().get("half"), "the same stair upside down is turned over");
        assertTrue(r.replacement(new BlockHit(3, 64, 5, "up", 3.5, 65, 5.5, upright), stairs, id -> true).isEmpty(),
                "already upright: nothing happens");
        // REPLACE keeps the rotation; with stairs in the hand the face decides the half
        r.mode.decode("replace");
        BlockInfo stoneStairs = new BlockInfo("minecraft:stone_stairs", Map.of("facing", "east", "half", "top"),
                Map.of("facing", List.of("north", "east", "south", "west"), "half", List.of("top", "bottom")), false, false);
        BlockHit onTop = new BlockHit(3, 64, 5, "up", 3.5, 65, 5.5, stoneStairs);
        Set<String> items = Set.of("minecraft:stone_stairs", "minecraft:oak_stairs");
        assertTrue(r.replacement(onTop, STONE, items::contains).isEmpty(), "stone on stone stairs: already stone");
        ItemSpec swapped = r.replacement(onTop, stairs, items::contains);
        assertEquals("minecraft:oak_stairs", swapped.id());
        assertEquals(Map.of("facing", "east", "half", "bottom"), swapped.blockState(), "stairs in the hand: upright on top");
        swapped = r.replacement(onTop, ItemSpec.ofBlock("minecraft:oak_planks"), items::contains);
        assertEquals(Map.of("facing", "east", "half", "top"), swapped.blockState(), "planks in the hand: the half stays");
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
        assertEquals(UseHandler.Decision.CANCEL, r.onUse(b, FakeBuilding.hit(FakeBuilding.block("minecraft:stone", false, false)), STONE),
                "already that block: nothing is placed or replaced");
        assertTrue(b.log.isEmpty());
        r.protect.set(false);
        assertEquals(UseHandler.Decision.CANCEL, r.onUse(b, FakeBuilding.hit(CHEST), STONE));
        b.creative = false;
        assertEquals(UseHandler.Decision.NORMAL, r.onUse(b, FakeBuilding.hit(DIRT), STONE), "creative only");
    }

    @Test
    void theFastKeysSwitchTheirSetting() {
        assertTrue(addon.fast.togglePlace());
        assertTrue(addon.fast.place.get());
        assertTrue(addon.fast.toggleBreak());
        assertFalse(addon.fast.togglePlace());
        assertFalse(addon.fast.place.get());
        assertTrue(addon.fast.breaking.get());
    }

    @Test
    void noClipFollowsTheKeyAndReportsWhenTheServerRefuses() {
        NoClip n = addon.noClip;
        assertTrue(n.toggle(b));
        assertTrue(b.noClip);
        assertFalse(n.refused(b));
        b.noClip = false;
        assertTrue(n.refused(b), "Lumora switched it off: the server refused");
        assertFalse(n.on());
        assertFalse(n.refused(b), "reported once");
        n.toggle(b);
        b.creative = false;
        addon.tick(b);
        assertFalse(n.on(), "off outside creative mode");
        assertFalse(b.noClip);
    }

    @Test
    void theHudElementsShowOnlyWorkingToolsWithTheirValue() {
        var t = new dev.lumora.api.i18n.Translations() {
            @Override
            public String translate(String key, Object... args) {
                return args.length == 0 ? key : key + args[0];
            }

            @Override
            public boolean has(String key) {
                return true;
            }

            @Override
            public String language() {
                return "en_us";
            }
        };
        assertEquals("", addon.toolValue(b, t, "replacer"));
        addon.replacer.toggle();
        assertEquals("building-utilities.setting.replacer_mode.default", addon.toolValue(b, t, "replacer"));
        addon.pool.toggle();
        b.creative = false;
        assertEquals("", addon.toolValue(b, t, "replacer"), "creative tools show only in creative mode");
        assertEquals("building-utilities.setting.pool_gradient.off", addon.toolValue(b, t, "pool"), "the pool works everywhere");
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
