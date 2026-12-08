package ru.duckcoder.desiredseries.desiredtweaks.client;

public enum TreasureFootstepColor {
    SPECTRAL_CYAN(0x5CF2E8),
    PHANTOM_GOLD(0xFFD966),
    ETHEREAL_WHITE(0xE6F4FF),
    EMERALD_MIST(0x66FFAA);

    private final int rgb;

    TreasureFootstepColor(int rgb) {
        this.rgb = rgb;
    }

    public int rgb() {
        return rgb;
    }
}
