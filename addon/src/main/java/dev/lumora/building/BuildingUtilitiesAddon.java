package dev.lumora.building;

import dev.lumora.api.Registration;
import dev.lumora.api.addon.AddonContext;
import dev.lumora.api.addon.LumoraAddon;
import dev.lumora.api.building.BlockHit;
import dev.lumora.api.building.Building;
import dev.lumora.api.building.ItemSpec;
import dev.lumora.api.building.UseHandler;
import dev.lumora.api.config.BooleanSetting;
import dev.lumora.api.config.SettingsGroup;
import dev.lumora.api.event.client.ClientTickEvent;
import dev.lumora.api.event.client.ResourcesReloadedEvent;
import dev.lumora.api.event.client.WorldLeaveEvent;
import dev.lumora.api.i18n.Translations;
import dev.lumora.api.input.Keys;

import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * BuildingUtilities: building tools for creative mode on the Lumora API 1.12 (Minecraft 26.1 and newer): Interaction
 * Control, Block Picker, Fast Place / Fast Break, Block Replacer, NoClip, Tinker, Color Picker, Hotbar Pool and Item
 * search. Everything is a normal game action a player in creative mode could also do by hand; no commands. Leaving
 * creative mode switches the tools off, except the Hotbar Pool, which only picks the hotbar slot like the number keys.
 */
public final class BuildingUtilitiesAddon implements LumoraAddon {
    public static final String ID = "building-utilities";
    static final String K = ID + ".";
    static final String S = ID + ".setting.";
    static final int START_COLOR = 0xFF55FF55;
    static final int END_COLOR = 0xFFFF5555;

    InteractionControl interaction;
    BlockPicker picker;
    FastClick fast;
    BlockReplacer replacer;
    NoClip noClip;
    Tinker tinker;
    ColorPicker color;
    HotbarPool pool;
    BooleanSetting search;
    private AddonContext context;
    private Building building;
    private Registration startMark;
    private Registration endMark;
    private String marked = "";

    @Override
    public void onInitialize(AddonContext context) {
        this.context = context;
        settings(context.configuration().settings());
    }

    void settings(SettingsGroup s) {
        interaction = new InteractionControl(s);
        picker = new BlockPicker(s);
        fast = new FastClick(s);
        replacer = new BlockReplacer(s);
        noClip = new NoClip(s);
        tinker = new Tinker(s);
        color = new ColorPicker(s);
        s.button("color_open", this::openColorPicker).requires(color.enabled).description(S + "color_open.description");
        pool = new HotbarPool(s, new Random());
        s.button("pool_open", this::openPool).requires(pool.enabled).description(S + "pool_open.description");
        search = s.toggle("search", true).section(S + "section.search").description(S + "search.description");
        s.button("search_open", this::openSearch).requires(search).description(S + "search_open.description");
    }

    @Override
    public void onEnable(AddonContext context) {
        this.context = context;
        Building b = context.building();
        building = b;
        Translations t = context.translations();
        if (!b.available()) {
            context.logger().warn("The building tools need Minecraft 26.1 or newer");
            return;
        }
        b.onUse((hit, held) -> onUse(b, hit, held));
        b.onPick(hit -> picker.pick(b, hit));
        key("interaction", Keys.G, interaction.enabled, () -> say("interaction", interaction.toggle()));
        key("replacer", Keys.UNBOUND, replacer.enabled, () -> say("replacer", replacer.toggle()));
        key("noclip", Keys.UNBOUND, noClip.enabled, () -> say("noclip", noClip.toggle(b)));
        context.keybinds().register("fast_place", K + "key.fast_place", Keys.UNBOUND, () -> {
            if (switchable(true, "fast_place")) {
                say("fast_place", fast.togglePlace());
            }
        });
        context.keybinds().register("fast_break", K + "key.fast_break", Keys.UNBOUND, () -> {
            if (switchable(true, "fast_break")) {
                say("fast_break", fast.toggleBreak());
            }
        });
        key("tinker", Keys.UNBOUND, tinker.enabled, () -> say("tinker", tinker.toggle()));
        key("pool", Keys.UNBOUND, pool.enabled, () -> {
            say("pool", pool.toggle());
            refreshMarks();
        });
        key("pool_start", Keys.UNBOUND, pool.enabled, () -> setPoint(true));
        key("pool_end", Keys.UNBOUND, pool.enabled, () -> setPoint(false));
        context.keybinds().register("color_picker", K + "key.color_picker", Keys.UNBOUND, this::openColorPicker);
        context.keybinds().register("item_search", K + "key.item_search", Keys.UNBOUND, this::openSearch);
        context.keybinds().register("pool_window", K + "key.pool_window", Keys.UNBOUND, this::openPool);
        context.events().subscribe(ClientTickEvent.class, e -> tick(b));
        context.events().subscribe(WorldLeaveEvent.class, e -> {
            switchOff(b);
            pool.active = false;
            replacer.forget();
        });
        context.events().subscribe(ResourcesReloadedEvent.class, e -> {
            color.forget();
            replacer.forget();
        });
        registerWidgets(b, t);
    }

    /** One HUD element per tool, stacked on the right; each shows only while its tool works. */
    private void registerWidgets(Building b, Translations t) {
        var style = context.theme().widgetStyle();
        List<String> ids = List.of("interaction", "replacer", "noclip", "tinker", "pool", "fast_place", "fast_break");
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            context.widgets().register(new ToolWidget(id, style, () -> t.translate(K + "tool." + id),
                    () -> toolValue(b, t, id), () -> previewValue(t, id), 0.30f + i * 0.045f));
        }
    }

    /** What the HUD element of a tool shows next to its name; "" while the tool is off. */
    String toolValue(Building b, Translations t, String id) {
        boolean creative = b.creative();
        return switch (id) {
            case "interaction" -> creative && interaction.on() ? t.translate(K + "state.on") : "";
            case "replacer" -> creative && replacer.on() ? t.translate(S + "replacer_mode." + replacer.mode.get()) : "";
            case "noclip" -> creative && noClip.on() ? t.translate(K + "state.on") : "";
            case "tinker" -> creative && tinker.on() ? t.translate(K + "state.on") : "";
            case "pool" -> pool.on() ? t.translate(S + "pool_gradient." + pool.gradient.get()) : "";
            case "fast_place" -> fast.useDelay(creative) >= 0 ? t.translate(K + "tool.ticks", fast.placeDelay.get()) : "";
            case "fast_break" -> fast.breakDelay(creative) >= 0 ? t.translate(K + "tool.ticks", fast.breakDelay.get()) : "";
            default -> "";
        };
    }

    private String previewValue(Translations t, String id) {
        return switch (id) {
            case "replacer" -> t.translate(S + "replacer_mode.default");
            case "pool" -> t.translate(S + "pool_gradient.off");
            case "fast_place" -> t.translate(K + "tool.ticks", fast.placeDelay.get());
            case "fast_break" -> t.translate(K + "tool.ticks", fast.breakDelay.get());
            default -> t.translate(K + "state.on");
        };
    }

    /** A key that switches a tool: only in creative mode (the pool keys also outside) and while its setting is on. */
    private void key(String id, int defaultKey, BooleanSetting enabled, Runnable action) {
        context.keybinds().register(id, K + "key." + id, defaultKey, () -> {
            if (switchable(enabled.get(), id)) {
                action.run();
            }
        });
    }

    private void say(String tool, boolean on) {
        Translations t = context.translations();
        context.notifications().info(t.translate(K + "tool." + tool), t.translate(K + (on ? "state.on" : "state.off")));
    }

    private boolean switchable(boolean enabled, String tool) {
        Translations t = context.translations();
        String title = t.translate(K + "tool." + (tool.startsWith("pool") ? "pool" : tool));
        if (!enabled) {
            context.notifications().warning(title, t.translate(K + "state.disabled"));
            return false;
        }
        if (!tool.startsWith("pool") && !building.creative()) {
            context.notifications().warning(title, t.translate(K + "state.creative_only"));
            return false;
        }
        return true;
    }

    /** One right-click on a block: Tinker, then the hotbar pool picks the slot, then Replacer, then Interaction Control. */
    UseHandler.Decision onUse(Building b, BlockHit hit, ItemSpec held) {
        boolean creative = b.creative();
        if (tinker.opens(hit, held, creative)) {
            if (context != null) {
                context.screens().open(new TinkerView(b, context.theme(), context.translations(), hit, this::closeView));
            }
            return UseHandler.Decision.CANCEL;
        }
        ItemSpec item = held;
        if (pool.on()) {
            ItemSpec[] bar = new ItemSpec[HotbarPool.SLOTS];
            for (int i = 0; i < bar.length; i++) {
                bar[i] = b.hotbar(i);
            }
            int slot = pool.choose(bar, HotbarPool.placedAt(hit));
            if (slot >= 0 && slot != b.selectedSlot()) {
                b.selectHotbar(slot);
                item = bar[slot];
            }
        }
        UseHandler.Decision d = replacer.onUse(b, hit, item);
        return d != UseHandler.Decision.NORMAL ? d : interaction.decide(hit, item, creative);
    }

    private void closeView() {
        if (context != null) {
            context.screens().back();
        }
    }

    // --- windows

    void openColorPicker() {
        if (context == null || building == null || !color.enabled.get()) {
            return;
        }
        Building b = building;
        Optional<BlockHit> target = b.target();
        int start = 0x808080;
        if (target.isPresent() && !target.get().block().isAir()) {
            start = b.averageColor(target.get().block().id());
        } else if (b.mainHand().block()) {
            start = b.itemColor(b.mainHand().id());
        }
        context.screens().open(new ColorPickerView(b, context.theme(), context.translations(), color, start,
                item -> giveToHotbar(b, item)));
    }

    /** Puts a block into the hotbar like the block picker (an existing slot first) and selects it. Creative only. */
    static boolean giveToHotbar(Building b, ItemSpec item) {
        if (!b.creative()) {
            return false;
        }
        ItemSpec[] bar = new ItemSpec[9];
        for (int i = 0; i < 9; i++) {
            bar[i] = b.hotbar(i);
        }
        BlockPicker.Plan p = BlockPicker.plan(bar, b.selectedSlot(), item, true);
        if (p.put() && !b.setCreativeSlot(p.slot(), item)) {
            return false;
        }
        b.selectHotbar(p.slot());
        return true;
    }

    void openSearch() {
        if (context == null || building == null || !search.get()) {
            return;
        }
        if (!building.creative()) {
            Translations t = context.translations();
            context.notifications().warning(t.translate(K + "tool.search"), t.translate(K + "state.creative_only"));
            return;
        }
        context.screens().open(new ItemSearchView(building, context.theme(), context.translations()));
    }

    void openPool() {
        if (context == null || building == null || !pool.enabled.get()) {
            return;
        }
        context.screens().open(new HotbarPoolView(building, context.theme(), context.translations(), pool, this::refreshMarks));
    }

    // --- gradient points

    private void setPoint(boolean start) {
        Optional<BlockHit> target = building.target();
        Translations t = context.translations();
        if (target.isEmpty()) {
            context.notifications().warning(t.translate(K + "tool.pool"), t.translate(K + "pool.no_target"));
            return;
        }
        int[] p = {target.get().x(), target.get().y(), target.get().z()};
        (start ? pool.start : pool.end).set(HotbarPool.text(p));
        context.notifications().info(t.translate(K + "tool.pool"),
                t.translate(K + (start ? "pool.start_set" : "pool.end_set"), HotbarPool.text(p)));
        refreshMarks();
    }

    /** Outlines the start (green) and end point (red) while the pool is on with a gradient. */
    void refreshMarks() {
        if (building == null || context == null) {
            return;
        }
        boolean show = pool.on() && !"off".equals(pool.gradient.get());
        String want = show ? pool.start.get() + "|" + pool.end.get() : "";
        if (want.equals(marked)) {
            return;
        }
        marked = want;
        if (startMark != null) {
            startMark.unregister();
            startMark = null;
        }
        if (endMark != null) {
            endMark.unregister();
            endMark = null;
        }
        if (!show) {
            return;
        }
        int[] s = pool.startPoint();
        int[] e = pool.endPoint();
        if (s != null) {
            startMark = building.highlight(s[0], s[1], s[2], START_COLOR);
        }
        if (e != null) {
            endMark = building.highlight(e[0], e[1], e[2], END_COLOR);
        }
    }

    // --- every tick

    /**
     * Every tick: delays to Lumora; outside creative mode the switched tools go off (the pool stays); NoClip that the
     * server refused is reported once.
     */
    void tick(Building b) {
        if (noClip.refused(b) && context != null) {
            Translations t = context.translations();
            context.notifications().warning(t.translate(K + "tool.noclip"), t.translate(K + "noclip.refused"));
        }
        if (!b.creative()) {
            switchOff(b);
        }
        fast.apply(b);
        refreshMarks();
    }

    /** Switches off the tools that only work in creative mode. */
    private void switchOff(Building b) {
        interaction.active = false;
        replacer.active = false;
        tinker.active = false;
        noClip.off(b);
    }

    @Override
    public void onDisable(AddonContext context) {
        if (interaction != null) {
            switchOff(building);
            pool.active = false;
            fast.reset();
            startMark = null;
            endMark = null;
            marked = "";
        }
        building = null;
    }
}
