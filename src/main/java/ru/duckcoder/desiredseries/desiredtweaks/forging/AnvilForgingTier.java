package ru.duckcoder.desiredseries.desiredtweaks.forging;

public final class AnvilForgingTier {
    public static final int MAX_TIER = 6;
    public static final int EMPTY_DIAMOND_RGB = 0x555555;

    private static final int[] TIER_COLORS = {
            0xB8C2CC, // Light gray / Iron
            0x4ADE80, // Emerald green
            0x38BDF8, // Sky-blue
            0xC084FC, // Amethyst-purple
            0xFBBF24, // Golden-amber
            0xF43F5E  // Crimson-mythical
    };

    private AnvilForgingTier() {}

    public static int fromRepairCost(int repairCost) {
        if (repairCost <= 0) {
            return 0;
        }
        int tier = 32 - Integer.numberOfLeadingZeros(repairCost);
        return Math.min(tier, MAX_TIER);
    }

    public static int colorForTier(int tier) {
        if (tier <= 0) {
            return EMPTY_DIAMOND_RGB;
        }
        int clamped = Math.min(tier, MAX_TIER);
        return TIER_COLORS[clamped - 1];
    }
}
