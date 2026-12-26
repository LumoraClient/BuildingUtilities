package dev.lumora.building;

import dev.lumora.api.Registration;
import dev.lumora.api.building.BlockHit;
import dev.lumora.api.building.BlockInfo;
import dev.lumora.api.building.Building;
import dev.lumora.api.building.ItemSpec;
import dev.lumora.api.building.PickHandler;
import dev.lumora.api.building.UseHandler;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A creative player with a hotbar; every action is written to {@link #log}. */
final class FakeBuilding implements Building {
    boolean creative = true;
    final ItemSpec[] hotbar = new ItemSpec[9];
    int selected;
    int useDelay = -1;
    int breakDelay = -1;
    final List<String> log = new ArrayList<>();
    UseHandler use;
    PickHandler pick;
    final Map<String, Integer> colors = new java.util.LinkedHashMap<>();
    final List<int[]> highlights = new ArrayList<>();

    FakeBuilding() {
        Arrays.fill(hotbar, ItemSpec.EMPTY);
    }

    /** Blocks by position, air elsewhere. */
    final Map<List<Integer>, BlockInfo> world = new java.util.HashMap<>();
    BlockHit broken;
    BlockHit placed;
    ItemSpec placedItem;

    static BlockInfo block(String id, boolean interactive, boolean container) {
        return new BlockInfo(id, Map.of(), Map.of(), interactive, container);
    }

    static BlockHit hit(BlockInfo block) {
        return new BlockHit(3, 64, 5, "up", 3.5, 65, 5.5, block);
    }

    @Override
    public boolean available() {
        return true;
    }

    @Override
    public boolean creative() {
        return creative;
    }

    @Override
    public Optional<BlockHit> target() {
        return Optional.empty();
    }

    @Override
    public BlockInfo block(int x, int y, int z) {
        return world.getOrDefault(List.of(x, y, z), BlockInfo.AIR);
    }

    @Override
    public int selectedSlot() {
        return selected;
    }

    @Override
    public void selectHotbar(int slot) {
        selected = slot;
        log.add("select " + slot);
    }

    @Override
    public ItemSpec hotbar(int slot) {
        return hotbar[slot];
    }

    @Override
    public ItemSpec mainHand() {
        return hotbar[selected];
    }

    @Override
    public boolean setCreativeSlot(int slot, ItemSpec item) {
        if (!creative) {
            return false;
        }
        hotbar[slot] = item;
        log.add("slot " + slot + " " + (item.isEmpty() ? "empty" : item.id()));
        return true;
    }

    @Override
    public ItemSpec pick(BlockHit hit, boolean withState) {
        ItemSpec s = ItemSpec.ofBlock(hit.block().id());
        return withState ? s.withBlockState(hit.block().properties()) : s;
    }

    @Override
    public boolean breakBlock(BlockHit hit) {
        broken = hit;
        log.add("break " + hit.block().id());
        return creative;
    }

    /** Whether a sign may be copied completely (operator rights). */
    boolean wholeSigns = true;

    @Override
    public boolean keepsContents(BlockHit hit) {
        return hit.block().id().endsWith("_sign") ? wholeSigns : !hit.block().container();
    }

    @Override
    public boolean place(BlockHit hit) {
        placed = hit;
        placedItem = hotbar[selected];
        log.add("place " + hotbar[selected].id());
        return creative;
    }

    @Override
    public void setUseDelay(int ticks) {
        useDelay = ticks;
        log.add("useDelay " + ticks);
    }

    @Override
    public void setBreakDelay(int ticks) {
        breakDelay = ticks;
        log.add("breakDelay " + ticks);
    }

    @Override
    public Registration onUse(UseHandler handler) {
        use = handler;
        return null;
    }

    @Override
    public List<String> blockIds() {
        return new ArrayList<>(colors.keySet());
    }

    @Override
    public int averageColor(String blockId) {
        return colors.getOrDefault(blockId, 0);
    }

    @Override
    public Registration highlight(int x, int y, int z, int argb) {
        int[] box = {x, y, z, argb};
        highlights.add(box);
        return new Registration() {
            @Override
            public void unregister() {
                highlights.remove(box);
            }

            @Override
            public boolean isActive() {
                return highlights.contains(box);
            }
        };
    }

    /** Block items the creative inventory has (for the Replacer's shape swap). */
    final java.util.Set<String> items = new java.util.LinkedHashSet<>();
    final Map<String, dev.lumora.api.building.BlockTraits> traits = new java.util.HashMap<>();
    final Map<String, Integer> itemColors = new java.util.HashMap<>();
    boolean noClip;

    @Override
    public List<ItemSpec> creativeItems(String search, boolean blocksOnly) {
        List<ItemSpec> out = new ArrayList<>();
        for (String id : items) {
            out.add(ItemSpec.ofBlock(id));
        }
        return out;
    }

    @Override
    public dev.lumora.api.building.BlockTraits blockTraits(String blockId) {
        return traits.getOrDefault(blockId, dev.lumora.api.building.BlockTraits.NONE);
    }

    @Override
    public int itemColor(String itemId) {
        return itemColors.getOrDefault(itemId, 0);
    }

    @Override
    public void setNoClip(boolean on) {
        noClip = on;
        log.add("noclip " + on);
    }

    @Override
    public boolean noClip() {
        return noClip;
    }

    @Override
    public Registration onPick(PickHandler handler) {
        pick = handler;
        return null;
    }
}
