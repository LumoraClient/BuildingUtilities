package dev.lumora.building;

import dev.lumora.api.building.Building;
import dev.lumora.api.config.BooleanSetting;
import dev.lumora.api.config.IntegerSetting;
import dev.lumora.api.config.SettingsGroup;

/**
 * Fast Place / Fast Break: a shorter wait between two placed or broken blocks while the mouse button is held
 * (Minecraft: 4 ticks for placing, 5 for breaking in creative). Creative mode only; the client applies the delay only
 * there as well. Nothing is sent faster than a player holding the button would send.
 */
final class FastClick {
    static final String K = BuildingUtilitiesAddon.ID + ".setting.";

    final BooleanSetting place;
    final IntegerSetting placeDelay;
    final BooleanSetting breaking;
    final IntegerSetting breakDelay;
    private int lastUse = Integer.MIN_VALUE;
    private int lastBreak = Integer.MIN_VALUE;

    FastClick(SettingsGroup s) {
        place = s.toggle("fast_place", false).section(K + "section.fast").description(K + "fast_place.description");
        placeDelay = s.slider("place_delay", 1, 0, 4).unit(" t").requires(place).description(K + "place_delay.description");
        breaking = s.toggle("fast_break", false).description(K + "fast_break.description");
        breakDelay = s.slider("break_delay", 1, 0, 5).unit(" t").requires(breaking).description(K + "break_delay.description");
    }

    /** The key: Fast Place on or off; returns the new state. */
    boolean togglePlace() {
        place.set(!place.get());
        return place.get();
    }

    /** The key: Fast Break on or off; returns the new state. */
    boolean toggleBreak() {
        breaking.set(!breaking.get());
        return breaking.get();
    }

    /** The wanted right-click delay, -1 = Minecraft's own. */
    int useDelay(boolean creative) {
        return creative && place.get() ? placeDelay.get() : -1;
    }

    /** The wanted break delay, -1 = Minecraft's own. */
    int breakDelay(boolean creative) {
        return creative && breaking.get() ? breakDelay.get() : -1;
    }

    /** Hands the delays to Lumora when they changed (every tick, cheap). */
    void apply(Building b) {
        boolean creative = b.creative();
        int use = useDelay(creative);
        int brk = breakDelay(creative);
        if (use != lastUse) {
            b.setUseDelay(use);
            lastUse = use;
        }
        if (brk != lastBreak) {
            b.setBreakDelay(brk);
            lastBreak = brk;
        }
    }

    /** Forgets what was handed over (the addon was switched off: Lumora dropped the delays). */
    void reset() {
        lastUse = Integer.MIN_VALUE;
        lastBreak = Integer.MIN_VALUE;
    }
}
