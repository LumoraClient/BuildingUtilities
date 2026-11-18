package dev.lumora.building;

import dev.lumora.api.building.Building;
import dev.lumora.api.config.BooleanSetting;
import dev.lumora.api.config.SettingsGroup;

/**
 * Phantom / Phase / NoClip, switched on with its key: while flying in creative mode the player flies through blocks.
 * In the own world (singleplayer or as LAN host) Lumora lets the player through; on other servers only as far as the
 * server accepts it. When the server puts the player back from inside a block, NoClip switches itself off and says so;
 * nothing is retried or bypassed.
 */
final class NoClip {
    static final String K = BuildingUtilitiesAddon.ID + ".setting.";

    final BooleanSetting enabled;
    /** Switched on with the key; off again outside creative mode or when the server refuses it. */
    boolean active;

    NoClip(SettingsGroup s) {
        enabled = s.toggle("noclip", true).section(K + "section.noclip").description(K + "noclip.description");
    }

    boolean on() {
        return enabled.get() && active;
    }

    /** The key: switches it on or off and tells Lumora; returns the new state. */
    boolean toggle(Building b) {
        active = !active;
        b.setNoClip(active);
        return active;
    }

    /** Every tick: true once when the server refused NoClip (Lumora switched it off), then it is off here too. */
    boolean refused(Building b) {
        if (active && enabled.get() && !b.noClip()) {
            active = false;
            return true;
        }
        if (active && !enabled.get()) {
            off(b);
        }
        return false;
    }

    void off(Building b) {
        if (active) {
            active = false;
            if (b != null) {
                b.setNoClip(false);
            }
        }
    }
}
