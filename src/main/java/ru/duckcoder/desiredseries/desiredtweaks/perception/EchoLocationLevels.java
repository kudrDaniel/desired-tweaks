package ru.duckcoder.desiredseries.desiredtweaks.perception;

import ru.duckcoder.desiredseries.desiredtweaks.perception.config.RadiusMap;

public final class EchoLocationLevels {
    private EchoLocationLevels() {}

    public static int radiusFor(int amplifier, RadiusMap map) {
        if (amplifier < 0) {
            throw new IllegalArgumentException("Negative amplifier: " + amplifier);
        }
        return amplifier == 0 ? map.level1() : map.level2();
    }
}