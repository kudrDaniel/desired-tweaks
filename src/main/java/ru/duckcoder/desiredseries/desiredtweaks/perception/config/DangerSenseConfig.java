package ru.duckcoder.desiredseries.desiredtweaks.perception.config;

import net.minecraft.resources.Identifier;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

public final class DangerSenseConfig {
    private static final Identifier VANILLA_ORES_TAG = Identifier.parse("minecraft:ores");
    private static final Identifier COMMON_ORES_TAG = Identifier.parse("c:ores");

    private final Set<Identifier> blockIds;
    private final Set<Identifier> blockTags;

    private DangerSenseConfig(Set<Identifier> blockIds, Set<Identifier> blockTags) {
        this.blockIds = Set.copyOf(blockIds);
        this.blockTags = Set.copyOf(blockTags);
    }

    public static DangerSenseConfig parse(List<? extends String> entries) {
        Set<Identifier> ids = new HashSet<>();
        Set<Identifier> tags = new HashSet<>();

        for (String raw : entries) {
            if (raw == null) continue;
            String trimmed = raw.trim();
            if (trimmed.isEmpty()) continue;

            if (trimmed.startsWith("#")) {
                tags.add(parseIdentifier(trimmed.substring(1).trim()));
            } else {
                ids.add(parseIdentifier(trimmed));
            }
        }
        return new DangerSenseConfig(ids, tags);
    }

    public boolean matches(Identifier blockId, Predicate<Identifier> tagLookup, OreHighlightConfig oreConfig) {
        if (isOre(blockId, tagLookup, oreConfig)) {
            return false;
        }
        if (!blockIds.isEmpty() && blockIds.contains(blockId)) {
            return true;
        }
        if (!blockTags.isEmpty()) {
            for (Identifier tag : blockTags) {
                if (tagLookup.test(tag)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isOre(Identifier blockId, Predicate<Identifier> tagLookup, OreHighlightConfig oreConfig) {
        if (tagLookup.test(VANILLA_ORES_TAG) || tagLookup.test(COMMON_ORES_TAG)) {
            return true;
        }
        return oreConfig != null && oreConfig.resolveColor(blockId, tagLookup).isPresent();
    }

    private static Identifier parseIdentifier(String value) {
        try {
            return Identifier.parse(value);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Invalid identifier in dangerSenseBlocks: " + value, e);
        }
    }
}
