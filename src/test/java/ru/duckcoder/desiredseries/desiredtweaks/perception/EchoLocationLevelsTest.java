package ru.duckcoder.desiredseries.desiredtweaks.perception;

import org.junit.jupiter.api.Test;
import ru.duckcoder.desiredseries.desiredtweaks.perception.config.RadiusMap;

import static org.junit.jupiter.api.Assertions.*;

class EchoLocationLevelsTest {

    @Test
    void amplifierZeroReturnsLevelOneRadius() {
        assertEquals(16, EchoLocationLevels.radiusFor(0, RadiusMap.DEFAULT));
    }

    @Test
    void amplifierOneReturnsLevelTwoRadius() {
        assertEquals(24, EchoLocationLevels.radiusFor(1, RadiusMap.DEFAULT));
    }

    @Test
    void amplifierAboveOneCapsAtLevelTwoRadius() {
        assertEquals(24, EchoLocationLevels.radiusFor(5, RadiusMap.DEFAULT));
    }

    @Test
    void negativeAmplifierThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> EchoLocationLevels.radiusFor(-1, RadiusMap.DEFAULT));
    }

    @Test
    void customRadiusMapIsRespected() {
        RadiusMap custom = new RadiusMap(8, 12);
        assertEquals(8,  EchoLocationLevels.radiusFor(0, custom));
        assertEquals(12, EchoLocationLevels.radiusFor(1, custom));
        assertEquals(12, EchoLocationLevels.radiusFor(5, custom));
    }
}