package com.OTCHIM.otchim_science.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal reader/writer for the Forge 1.12 {@code .cfg} format that the mod's
 * configs use (categories with {@code name { key=value }}, '#' comments,
 * typed keys such as {@code I:"minecraft:desert"=20}).
 *
 * <p>The on-disk format is intentionally kept compatible with the 1.12.2
 * server configs (ManaManager / InfuserConfig), so existing files keep
 * working without regeneration.</p>
 */
public final class CfgFile {

    public static final class Section {
        private final String name;
        private final Map<String, String> values = new LinkedHashMap<>();
        private final Map<String, Character> types = new LinkedHashMap<>();
        private final Map<String, String> comments = new LinkedHashMap<>();

        private Section(String name) {
            this.name = name;
        }

        public String name() {
            return name;
        }

        private void put(String key, char type, String raw, String comment) {
            values.put(key, raw);
            types.put(key, type);
            if (comment != null) {
                comments.put(key, comment);
            }
        }
    }

    private final Map<String, Section> sections = new LinkedHashMap<>();
    private boolean changed;

    private CfgFile() {
    }

    // ------------------------------------------------------------------ load

    public static CfgFile load(Path path) {
        CfgFile cfg = new CfgFile();
        if (path == null || !Files.exists(path)) {
            return cfg;
        }
        try {
            List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
            cfg.parse(lines);
        } catch (IOException ignored) {
        }
        return cfg;
    }

    private void parse(List<String> lines) {
        Section current = null;
        String pendingComment = null;
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("#")) {
                pendingComment = pendingComment == null ? line : pendingComment + "\n" + line;
                continue;
            }
            if (line.endsWith("{")) {
                String name = line.substring(0, line.length() - 1).trim();
                current = sections.computeIfAbsent(name, Section::new);
                pendingComment = null;
                continue;
            }
            if (line.equals("}")) {
                current = null;
                pendingComment = null;
                continue;
            }
            int eq = line.indexOf('=');
            if (eq <= 0 || current == null) {
                continue;
            }
            String key = line.substring(0, eq).trim();
            String value = line.substring(eq + 1).trim();

            char type = 'S';
            if (key.length() > 2 && key.charAt(1) == ':') {
                type = key.charAt(0);
                key = key.substring(2);
            }
            key = unquote(key);
            value = unquote(value);

            if (type == 'I' || type == 'D' || type == 'B' || type == 'S') {
                current.put(key, type, value, pendingComment);
            } else {
                current.put(key, 'S', value, pendingComment);
            }
            pendingComment = null;
        }
    }

    // ------------------------------------------------------------------ access

    public Section section(String name) {
        return sections.computeIfAbsent(name, s -> {
            changed = true;
            return new Section(s);
        });
    }

    public Section existingSection(String name) {
        return sections.get(name);
    }

    public List<String> sectionNames() {
        return new ArrayList<>(sections.keySet());
    }

    public int getInt(Section section, String key, int def, String comment) {
        String raw = section.values.get(key);
        if (raw == null) {
            section.put(key, 'I', Integer.toString(def), comment);
            changed = true;
            return def;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public double getDouble(Section section, String key, double def, String comment) {
        String raw = section.values.get(key);
        if (raw == null) {
            section.put(key, 'D', Double.toString(def), comment);
            changed = true;
            return def;
        }
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public String getString(Section section, String key, String def, String comment) {
        String raw = section.values.get(key);
        if (raw == null) {
            section.put(key, 'S', def, comment);
            changed = true;
            return def;
        }
        return raw;
    }

    public boolean getBoolean(Section section, String key, boolean def, String comment) {
        String raw = section.values.get(key);
        if (raw == null) {
            section.put(key, 'B', Boolean.toString(def), comment);
            changed = true;
            return def;
        }
        return Boolean.parseBoolean(raw.trim());
    }

    public boolean wasChanged() {
        return changed;
    }

    public void markChanged() {
        this.changed = true;
    }

    // ------------------------------------------------------------------ save

    public void save(Path path) {
        StringBuilder sb = new StringBuilder("# Configuration file\n\n");
        for (Section section : sections.values()) {
            sb.append(section.name).append(" {\n");
            boolean first = true;
            for (Map.Entry<String, String> entry : section.values.entrySet()) {
                if (!first) {
                    sb.append('\n');
                }
                first = false;
                String comment = section.comments.get(entry.getKey());
                if (comment != null) {
                    for (String line : comment.split("\n")) {
                        sb.append("    ").append(line).append('\n');
                    }
                }
                char type = section.types.getOrDefault(entry.getKey(), 'S');
                sb.append("    ").append(type).append(':')
                        .append(quoteKey(entry.getKey())).append('=')
                        .append(entry.getValue()).append('\n');
            }
            sb.append("}\n\n");
        }
        try {
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            Files.writeString(path, sb.toString(), StandardCharsets.UTF_8);
            changed = false;
        } catch (IOException ignored) {
        }
    }

    // ------------------------------------------------------------------ util

    private static String unquote(String s) {
        if (s.length() >= 2 && s.charAt(0) == '"' && s.charAt(s.length() - 1) == '"') {
            return s.substring(1, s.length() - 1);
        }
        return s;
    }

    private static String quoteKey(String key) {
        return key.indexOf(':') >= 0 || key.indexOf(' ') >= 0 ? '"' + key + '"' : key;
    }
}