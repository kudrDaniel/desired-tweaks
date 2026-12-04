package ru.duckcoder.desiredseries.desiredtweaks.perception.config;

import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Древовидная конфигурация подсветки руд.
 *
 * <p>Формат строки: {@code key=value} пары, разделённые {@code ;}.
 * Допустимые ключи: {@code name} (обязателен), {@code parent}, {@code id},
 * {@code tag} (с префиксом {@code #}), {@code color} (HEX {@code #RRGGBB}).
 *
 * <p>Разрешение цвета: побеждает наиболее специфичное правило
 * ({@code id} > тег с бо́льшим числом сегментов пути > тег с меньшим);
 * при равной специфичности — то, что встречается в конфиге раньше.
 * Недостающие параметры (в частности, цвет) наследуются от родителя по цепочке.
 */
public final class OreHighlightConfig {

    private final List<Rule> rules;

    private OreHighlightConfig(List<Rule> rules) {
        this.rules = List.copyOf(rules);
    }

    public static OreHighlightConfig parse(List<? extends String> lines) {
        List<Rule> rules = new ArrayList<>();
        Set<String> seenNames = new HashSet<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) continue;
            Rule rule = parseLine(line, i);
            if (!seenNames.add(rule.name)) {
                throw new IllegalArgumentException("Duplicate rule name: " + rule.name);
            }
            rules.add(rule);
        }

        Map<String, Rule> byName = new HashMap<>();
        for (Rule rule : rules) byName.put(rule.name, rule);

        for (Rule rule : rules) {
            if (rule.parentName != null) {
                Rule parent = byName.get(rule.parentName);
                if (parent == null) {
                    throw new IllegalArgumentException("Unknown parent: " + rule.parentName);
                }
                rule.parent = parent;
            }
        }

        for (Rule rule : rules) {
            Set<Rule> visited = new HashSet<>();
            Rule cursor = rule;
            while (cursor != null) {
                if (!visited.add(cursor)) {
                    throw new IllegalArgumentException("Cyclic parent chain at: " + rule.name);
                }
                cursor = cursor.parent;
            }
        }

        return new OreHighlightConfig(rules);
    }

    public Optional<Integer> resolveColor(Identifier blockId, Predicate<Identifier> tagLookup) {
        Rule best = null;
        int bestScore = Integer.MIN_VALUE;
        for (Rule rule : rules) {
            if (!rule.matches(blockId, tagLookup)) continue;
            int score = rule.specificity();
            if (score > bestScore) {
                bestScore = score;
                best = rule;
            }
        }
        if (best == null) return Optional.empty();

        Rule cursor = best;
        while (cursor != null) {
            if (cursor.color != null) return Optional.of(cursor.color);
            cursor = cursor.parent;
        }
        return Optional.empty();
    }

    private static Rule parseLine(String line, int index) {
        Map<String, String> kv = new LinkedHashMap<>();
        for (String part : line.split(";")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) continue;
            int eq = trimmed.indexOf('=');
            if (eq <= 0) {
                throw new IllegalArgumentException("Invalid key=value pair: " + trimmed);
            }
            kv.put(trimmed.substring(0, eq).trim(), trimmed.substring(eq + 1).trim());
        }

        String name = kv.get("name");
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("Rule #" + index + " is missing a name");
        }

        Rule rule = new Rule();
        rule.name = name;
        rule.parentName = kv.get("parent");

        String idStr = kv.get("id");
        String tagStr = kv.get("tag");
        if (idStr != null && tagStr != null) {
            throw new IllegalArgumentException("Rule '" + name + "' cannot have both id and tag");
        }
        if (idStr != null) {
            for (String id : idStr.split(",")) {
                rule.ids.add(parseIdentifier(id.trim()));
            }
        }
        if (tagStr != null) {
            for (String tag : tagStr.split(",")) {
                if (!tag.trim().startsWith("#")) {
                    throw new IllegalArgumentException("Tag must start with '#' in rule '" + name + "'");
                }
                rule.tags.add(parseIdentifier(tag.trim().substring(1)));
            }
        }

        String color = kv.get("color");
        if (color != null) rule.color = parseHexColor(color);

        return rule;
    }

    private static Identifier parseIdentifier(String value) {
        try {
            return Identifier.parse(value);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Invalid identifier: " + value, e);
        }
    }

    private static int parseHexColor(String value) {
        if (value.length() != 7 || value.charAt(0) != '#') {
            throw new IllegalArgumentException("Invalid hex color: " + value);
        }
        try {
            int rgb = Integer.parseInt(value.substring(1), 16);
            return 0xFF000000 | rgb;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid hex color: " + value, e);
        }
    }

    private static int countPathSegments(String path) {
        int segments = 1;
        for (int i = 0; i < path.length(); i++) {
            if (path.charAt(i) == '/') segments++;
        }
        return segments;
    }

    private static final class Rule {
        String name;
        String parentName;
        Rule parent;
        Set<Identifier> ids = new HashSet<>();   // Изменено
        Set<Identifier> tags = new HashSet<>();  // Изменено
        Integer color;

        boolean matches(Identifier blockId, Predicate<Identifier> tagLookup) {
            if (!ids.isEmpty() && ids.contains(blockId)) return true;
            if (!tags.isEmpty()) {
                for (Identifier tag : tags) {
                    if (tagLookup.test(tag)) return true;
                }
            }
            return false;
        }

        int specificity() {
            if (!ids.isEmpty()) return 1_000_000;
            if (!tags.isEmpty()) {
                int maxDepth = 0;
                for (Identifier tag : tags) {
                    maxDepth = Math.max(maxDepth, countPathSegments(tag.getPath()));
                }
                return maxDepth;
            }
            return 0;
        }
    }
}