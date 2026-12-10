package ru.duckcoder.desiredseries.desiredtweaks.forging;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AnvilForgingTierTest {

    @Test
    void mapsVanillaRepairCostToExpectedTiers() {
        assertEquals(0, AnvilForgingTier.fromRepairCost(0));
        assertEquals(0, AnvilForgingTier.fromRepairCost(-5));
        assertEquals(1, AnvilForgingTier.fromRepairCost(1));
        assertEquals(2, AnvilForgingTier.fromRepairCost(3));
        assertEquals(3, AnvilForgingTier.fromRepairCost(7));
        assertEquals(4, AnvilForgingTier.fromRepairCost(15));
        assertEquals(5, AnvilForgingTier.fromRepairCost(31));
        assertEquals(6, AnvilForgingTier.fromRepairCost(63));
    }

    @Test
    void clampsNonStandardAndExcessiveRepairCostsToMaxTier() {
        assertEquals(2, AnvilForgingTier.fromRepairCost(2));
        assertEquals(4, AnvilForgingTier.fromRepairCost(10));
        assertEquals(AnvilForgingTier.MAX_TIER, AnvilForgingTier.fromRepairCost(127));
        assertEquals(AnvilForgingTier.MAX_TIER, AnvilForgingTier.fromRepairCost(Integer.MAX_VALUE));
    }

    @Test
    void returnsDistinctColorsForEachProgressionTier() {
        assertEquals(AnvilForgingTier.EMPTY_DIAMOND_RGB, AnvilForgingTier.colorForTier(0));

        int prevColor = AnvilForgingTier.EMPTY_DIAMOND_RGB;
        for (int tier = 1; tier <= AnvilForgingTier.MAX_TIER; tier++) {
            int color = AnvilForgingTier.colorForTier(tier);
            assertNotEquals(prevColor, color, "Каждый уровень прогрессии должен иметь свой цвет");
            prevColor = color;
        }

        assertEquals(AnvilForgingTier.colorForTier(AnvilForgingTier.MAX_TIER), AnvilForgingTier.colorForTier(99));
    }
}
