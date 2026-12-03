package ru.duckcoder.desiredseries.desiredtweaks.perception.config;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class OreHighlightConfigTest {

    private static final Identifier DIAMOND_ORE = Identifier.parse("minecraft:diamond_ore");
    private static final Identifier IRON_ORE    = Identifier.parse("minecraft:iron_ore");
    private static final Identifier OAK_LOG     = Identifier.parse("minecraft:oak_log");

    private static final Identifier ORE_TAG     = Identifier.parse("minecraft:ores");
    private static final Identifier DIAMOND_TAG = Identifier.parse("c:ores/diamond");

    @Test
    void resolvesExactIdColor() {
        var cfg = OreHighlightConfig.parse(List.of(
                "name=diamond; id=minecraft:diamond_ore; color=#4AEDD9"
        ));
        assertEquals(Optional.of(0xFF4AEDD9), cfg.resolveColor(DIAMOND_ORE, t -> false));
    }

    @Test
    void resolvesTaggedBlockColor() {
        var cfg = OreHighlightConfig.parse(List.of(
                "name=ores; tag=#minecraft:ores; color=#FFFFFF"
        ));
        assertEquals(Optional.of(0xFFFFFFFF), cfg.resolveColor(DIAMOND_ORE, t -> t.equals(ORE_TAG)));
    }

    @Test
    void unmatchedBlockReturnsEmpty() {
        var cfg = OreHighlightConfig.parse(List.of(
                "name=diamond; id=minecraft:diamond_ore; color=#4AEDD9"
        ));
        assertEquals(Optional.empty(), cfg.resolveColor(OAK_LOG, t -> false));
    }

    @Test
    void childInheritsParentColorWhenMissing() {
        var cfg = OreHighlightConfig.parse(List.of(
                "name=ores; tag=#minecraft:ores; color=#FFFFFF",
                "name=diamond; parent=ores; id=minecraft:diamond_ore"
        ));
        assertEquals(Optional.of(0xFFFFFFFF), cfg.resolveColor(DIAMOND_ORE, t -> t.equals(ORE_TAG)));
    }

    @Test
    void childOverridesParentColor() {
        var cfg = OreHighlightConfig.parse(List.of(
                "name=ores; tag=#minecraft:ores; color=#FFFFFF",
                "name=diamond; parent=ores; id=minecraft:diamond_ore; color=#4AEDD9"
        ));
        assertEquals(Optional.of(0xFF4AEDD9), cfg.resolveColor(DIAMOND_ORE, t -> t.equals(ORE_TAG)));
        assertEquals(Optional.of(0xFFFFFFFF), cfg.resolveColor(IRON_ORE, t -> t.equals(ORE_TAG)));
    }

    @Test
    void specificIdBeatsGeneralTag() {
        var cfg = OreHighlightConfig.parse(List.of(
                "name=ores; tag=#minecraft:ores; color=#FFFFFF",
                "name=iron; id=minecraft:iron_ore; color=#D8AF93"
        ));
        assertEquals(Optional.of(0xFFD8AF93), cfg.resolveColor(IRON_ORE, t -> t.equals(ORE_TAG)));
    }

    @Test
    void specificTagBeatsGeneralTag() {
        var cfg = OreHighlightConfig.parse(List.of(
                "name=ores; tag=#minecraft:ores; color=#FFFFFF",
                "name=diamond_tag; tag=#c:ores/diamond; color=#4AEDD9"
        ));
        Set<Identifier> tags = Set.of(ORE_TAG, DIAMOND_TAG);
        assertEquals(Optional.of(0xFF4AEDD9), cfg.resolveColor(DIAMOND_ORE, tags::contains));
    }

    @Test
    void earlierRuleWinsOnTie() {
        var cfg = OreHighlightConfig.parse(List.of(
                "name=first; id=minecraft:diamond_ore; color=#111111",
                "name=second; id=minecraft:diamond_ore; color=#222222"
        ));
        assertEquals(Optional.of(0xFF111111), cfg.resolveColor(DIAMOND_ORE, t -> false));
    }

    @Test
    void unknownParentThrows() {
        assertThrows(IllegalArgumentException.class, () -> OreHighlightConfig.parse(List.of(
                "name=orphan; parent=missing; id=minecraft:diamond_ore; color=#FFFFFF"
        )));
    }

    @Test
    void ruleWithBothIdAndTagThrows() {
        assertThrows(IllegalArgumentException.class, () -> OreHighlightConfig.parse(List.of(
                "name=bad; id=minecraft:diamond_ore; tag=#minecraft:ores; color=#FFFFFF"
        )));
    }

    @Test
    void cyclicParentThrows() {
        assertThrows(IllegalArgumentException.class, () -> OreHighlightConfig.parse(List.of(
                "name=a; parent=b; id=minecraft:diamond_ore",
                "name=b; parent=a; tag=#minecraft:ores"
        )));
    }

    @Test
    void invalidHexColorThrows() {
        assertThrows(IllegalArgumentException.class, () -> OreHighlightConfig.parse(List.of(
                "name=x; id=minecraft:diamond_ore; color=not-a-color"
        )));
    }
}