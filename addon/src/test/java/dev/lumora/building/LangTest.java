package dev.lumora.building;

import dev.lumora.api.config.ButtonSetting;
import dev.lumora.api.config.ChoiceSetting;
import dev.lumora.api.config.Setting;
import dev.lumora.api.config.SettingsGroup;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every text the addon shows is in both language files, and both files have the same keys. */
class LangTest {
    static final String ID = BuildingUtilitiesAddon.ID;

    static Set<String> keys(String lang) throws Exception {
        try (InputStream in = LangTest.class.getResourceAsStream("/assets/building-utilities/lang/" + lang + ".json")) {
            String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            Set<String> out = new TreeSet<>();
            Matcher m = Pattern.compile("\"([a-z0-9_.-]+)\"\\s*:").matcher(json);
            while (m.find()) {
                out.add(m.group(1));
            }
            return out;
        }
    }

    @Test
    void bothLanguagesHaveTheSameKeys() throws Exception {
        assertEquals(keys("de_de"), keys("en_us"));
    }

    @Test
    void everySettingHasANameADescriptionAndItsOptions() throws Exception {
        String p = ID + ".setting.";
        SettingsGroup s = new SettingsGroup(p);
        new BuildingUtilitiesAddon().settings(s);
        Set<String> de = keys("de_de");
        List<String> missing = new ArrayList<>();
        for (Setting<?> setting : s.all()) {
            List<String> need = new ArrayList<>(List.of(p + setting.key(), p + setting.key() + ".description"));
            if (setting.sectionKey() != null) {
                need.add(setting.sectionKey());
            }
            if (setting instanceof ChoiceSetting c) {
                for (String o : c.options()) {
                    need.add(p + setting.key() + "." + o);
                }
            }
            if (setting instanceof ButtonSetting b) {
                need.add(b.labelKey());
            }
            for (String k : need) {
                if (!de.contains(k)) {
                    missing.add(k);
                }
            }
        }
        assertTrue(missing.isEmpty(), "missing: " + missing);
    }

    @Test
    void everyKeyUsedInTheCodeExists() throws Exception {
        Set<String> de = keys("de_de");
        List<String> missing = new ArrayList<>();
        Pattern prefix = Pattern.compile("static final String ([KS]) = BuildingUtilitiesAddon\\.ID \\+ \"([a-z_.]*)\";"
                + "|static final String ([KS]) = ID \\+ \"([a-z_.]*)\";");
        Pattern used = Pattern.compile("\\b([KS]) \\+ \"([a-z0-9_.]+)\"");
        try (var files = Files.walk(Path.of("src/main/java"))) {
            for (Path f : files.filter(x -> x.toString().endsWith(".java")).toList()) {
                String src = Files.readString(f);
                java.util.Map<String, String> prefixes = new java.util.HashMap<>();
                Matcher pm = prefix.matcher(src);
                while (pm.find()) {
                    String name = pm.group(1) != null ? pm.group(1) : pm.group(3);
                    String suffix = pm.group(1) != null ? pm.group(2) : pm.group(4);
                    prefixes.put(name, ID + suffix);
                }
                Matcher m = used.matcher(src);
                while (m.find()) {
                    String base = prefixes.get(m.group(1));
                    if (base == null || m.group(2).endsWith(".")) {
                        continue; // completed at runtime, checked below
                    }
                    if (!de.contains(base + m.group(2))) {
                        missing.add(f.getFileName() + ": " + base + m.group(2));
                    }
                }
            }
        }
        List<String> runtime = new ArrayList<>();
        for (String tool : List.of("interaction", "replacer", "tinker", "pool", "search")) {
            runtime.add(ID + ".tool." + tool);
        }
        for (String key : List.of("interaction", "replacer", "tinker", "pool", "pool_start", "pool_end")) {
            runtime.add(ID + ".key." + key);
        }
        for (String s : List.of("on", "off", "disabled", "creative_only")) {
            runtime.add(ID + ".state." + s);
        }
        for (String c : ColorPickerView.CATEGORIES) {
            runtime.add(ID + ".color.cat." + c);
        }
        for (String g : List.of("off", "1d", "2d", "3d")) {
            runtime.add(ID + ".pool.gradient." + g);
            runtime.add(ID + ".setting.pool_gradient." + g);
        }
        for (String k : runtime) {
            if (!de.contains(k)) {
                missing.add(k);
            }
        }
        assertTrue(missing.isEmpty(), "missing: " + missing);
    }
}
