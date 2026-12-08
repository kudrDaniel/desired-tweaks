package ru.duckcoder.desiredseries.desiredtweaks.perception.config;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DangerSenseConfigTest {
    private static final Identifier TNT = Identifier.parse("minecraft:tnt");
    private static final Identifier COBWEB = Identifier.parse("minecraft:cobweb");
    private static final Identifier STONE = Identifier.parse("minecraft:stone");
    private static final Identifier DIAMOND_ORE = Identifier.parse("minecraft:diamond_ore");
    private static final Identifier MODDED_ORE = Identifier.parse("create:zinc_ore");

    private static final Identifier DANGER_TAG = Identifier.parse("desiredtweaks:dangerous_blocks");
    private static final Identifier VANILLA_ORES = Identifier.parse("minecraft:ores");
    private static final Identifier COMMON_ORES = Identifier.parse("c:ores");

    private static final OreHighlightConfig ORE_CONFIG = OreHighlightConfig.parse(List.of(
            "name=diamond; id=minecraft:diamond_ore; color=#4AEDD9"
    ));

    @Test
    void matchesExactBlockIdAndTag() {
        DangerSenseConfig cfg = DangerSenseConfig.parse(List.of(
                "#desiredtweaks:dangerous_blocks",
                "minecraft:tnt"
        ));

        assertTrue(cfg.matches(TNT, t -> false, ORE_CONFIG));
        assertTrue(cfg.matches(COBWEB, t -> t.equals(DANGER_TAG), ORE_CONFIG));
        assertFalse(cfg.matches(STONE, t -> false, ORE_CONFIG));
    }

    @Test
    void blocksOresEvenIfExplicitlyListedInConfig() {
        DangerSenseConfig cfg = DangerSenseConfig.parse(List.of(
                "minecraft:diamond_ore",
                "create:zinc_ore",
                "#minecraft:ores",
                "#c:ores"
        ));

        assertFalse(cfg.matches(DIAMOND_ORE, t -> Set.of(VANILLA_ORES).contains(t), ORE_CONFIG),
                "Ванильная руда должна жестко отклоняться Anti-Ore защитой");
        assertFalse(cfg.matches(MODDED_ORE, t -> Set.of(COMMON_ORES).contains(t), ORE_CONFIG),
                "Модовая руда с тегом #c:ores должна отклоняться");
        assertFalse(cfg.matches(DIAMOND_ORE, t -> false, ORE_CONFIG),
                "Руда из правила OreHighlightConfig должна отклоняться даже без тегов");
    }

    @Test
    void invalidIdentifierThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> DangerSenseConfig.parse(List.of("invalid identifier with spaces")));
    }
}
