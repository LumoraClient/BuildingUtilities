package dev.lumora.building;

import dev.lumora.api.addon.AddonContext;
import dev.lumora.api.addon.LumoraAddon;
import dev.lumora.api.building.Building;
import dev.lumora.api.building.UseHandler;
import dev.lumora.api.config.SettingsGroup;
import dev.lumora.api.event.client.ClientTickEvent;
import dev.lumora.api.event.client.WorldLeaveEvent;
import dev.lumora.api.i18n.Translations;
import dev.lumora.api.input.Keys;

import java.util.ArrayList;
import java.util.List;

/**
 * BuildingUtilities: building tools for creative mode on the Lumora API 1.10 (Minecraft 26.1 and newer). Stage 1:
 * Interaction Control, Block Picker, Fast Place / Fast Break and Block Replacer. Everything is a normal game action a
 * player in creative mode could also do by hand; no commands. Leaving creative mode switches the tools off.
 */
public final class BuildingUtilitiesAddon implements LumoraAddon {
    public static final String ID = "building-utilities";
    static final String K = ID + ".";

    InteractionControl interaction;
    BlockPicker picker;
    FastClick fast;
    BlockReplacer replacer;

    @Override
    public void onInitialize(AddonContext context) {
        settings(context.configuration().settings());
    }

    void settings(SettingsGroup s) {
        interaction = new InteractionControl(s);
        picker = new BlockPicker(s);
        fast = new FastClick(s);
        replacer = new BlockReplacer(s);
    }

    @Override
    public void onEnable(AddonContext context) {
        Building b = context.building();
        Translations t = context.translations();
        if (!b.available()) {
            context.logger().warn("The building tools need Minecraft 26.1 or newer");
            return;
        }
        // the replacer first: a replaced click must not also count as a sneak click
        b.onUse((hit, held) -> {
            UseHandler.Decision d = replacer.onUse(b, hit, held);
            return d != UseHandler.Decision.NORMAL ? d : interaction.decide(hit, held, b.creative());
        });
        b.onPick(hit -> picker.pick(b, hit));
        context.keybinds().register("interaction", K + "key.interaction", Keys.G, () -> {
            if (switchable(context, b, interaction.enabled.get(), "interaction")) {
                boolean on = interaction.toggle();
                context.notifications().info(t.translate(K + "tool.interaction"), t.translate(K + (on ? "state.on" : "state.off")));
            }
        });
        context.keybinds().register("replacer", K + "key.replacer", Keys.UNBOUND, () -> {
            if (switchable(context, b, replacer.enabled.get(), "replacer")) {
                boolean on = replacer.toggle();
                context.notifications().info(t.translate(K + "tool.replacer"), t.translate(K + (on ? "state.on" : "state.off")));
            }
        });
        context.events().subscribe(ClientTickEvent.class, e -> tick(b));
        context.events().subscribe(WorldLeaveEvent.class, e -> {
            interaction.active = false;
            replacer.active = false;
        });
        context.widgets().register(new ToolsWidget(context.theme().widgetStyle(), () -> activeTools(b, t),
                List.of(t.translate(K + "tool.interaction"), t.translate(K + "tool.replacer") + ": "
                        + t.translate(K + "setting.replacer_mode.default"))));
    }

    /** A tool can only be switched on in creative mode and while its setting is on; tells the player otherwise. */
    private static boolean switchable(AddonContext context, Building b, boolean enabled, String tool) {
        Translations t = context.translations();
        if (!enabled) {
            context.notifications().warning(t.translate(K + "tool." + tool), t.translate(K + "state.disabled"));
            return false;
        }
        if (!b.creative()) {
            context.notifications().warning(t.translate(K + "tool." + tool), t.translate(K + "state.creative_only"));
            return false;
        }
        return true;
    }

    /** Every tick: delays to Lumora, and outside creative mode the switched tools go off. */
    void tick(Building b) {
        if (!b.creative()) {
            interaction.active = false;
            replacer.active = false;
        }
        fast.apply(b);
    }

    /** The lines of the HUD widget: the tools working right now. */
    List<String> activeTools(Building b, Translations t) {
        List<String> out = new ArrayList<>(4);
        if (!b.creative()) {
            return out;
        }
        if (interaction.on()) {
            out.add(t.translate(K + "tool.interaction"));
        }
        if (replacer.on()) {
            out.add(t.translate(K + "tool.replacer") + ": " + t.translate(K + "setting.replacer_mode." + replacer.mode.get()));
        }
        if (fast.useDelay(true) >= 0) {
            out.add(t.translate(K + "tool.fast_place", fast.placeDelay.get()));
        }
        if (fast.breakDelay(true) >= 0) {
            out.add(t.translate(K + "tool.fast_break", fast.breakDelay.get()));
        }
        return out;
    }

    @Override
    public void onDisable(AddonContext context) {
        if (interaction != null) {
            interaction.active = false;
            replacer.active = false;
            fast.reset();
        }
    }
}
