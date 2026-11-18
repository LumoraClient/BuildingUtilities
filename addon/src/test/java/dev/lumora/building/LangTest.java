package dev.lumora.building;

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
        String p = BuildingUtilitiesAddon.ID + ".setting.";
        SettingsGroup s = new SettingsGroup(p);
        new BuildingUtilitiesAddon().settings(s);
        Set<String> de = keys("de_de");
        List<String> missing = new ArrayList<>();
        for (Setting<?> setting : s.all()) {
            for (String k : List.of(p + setting.key(), p + setting.key() + ".description")) {
                if (!de.contains(k)) {
                    missing.add(k);
                }
            }
            if (setting.sectionKey() != null && !de.contains(setting.sectionKey())) {
                missing.add(setting.sectionKey());
            }
            if (setting instanceof ChoiceSetting c) {
                for (String o : c.options()) {
                    if (!de.contains(p + setting.key() + "." + o)) {
                        missing.add(p + setting.key() + "." + o);
                    }
                }
            }
        }
        assertTrue(missing.isEmpty(), "missing: " + missing);
    }

    @Test
    void everyKeyUsedInTheCodeExists() throws Exception {
        Set<String> de = keys("de_de");
        List<String> missing = new ArrayList<>();
        Pattern used = Pattern.compile("K \\+ \"([a-z_.]+)\"");
        try (var files = Files.walk(Path.of("src/main/java"))) {
            for (Path f : files.filter(x -> x.toString().endsWith(".java")).toList()) {
                Matcher m = used.matcher(Files.readString(f));
                while (m.find()) {
                    String suffix = m.group(1);
                    if (suffix.endsWith(".")) {
                        continue; // a prefix completed at runtime (tool., state., …), checked below
                    }
                    String full = f.getFileName().toString().equals("BuildingUtilitiesAddon.java")
                            ? BuildingUtilitiesAddon.ID + "." + suffix : BuildingUtilitiesAddon.ID + ".setting." + suffix;
                    if (!de.contains(full)) {
                        missing.add(full);
                    }
                }
            }
        }
        for (String k : List.of("tool.interaction", "tool.replacer", "state.on", "state.off", "state.disabled", "state.creative_only")) {
            if (!de.contains(BuildingUtilitiesAddon.ID + "." + k)) {
                missing.add(k);
            }
        }
        assertTrue(missing.isEmpty(), "missing: " + missing);
    }
}
