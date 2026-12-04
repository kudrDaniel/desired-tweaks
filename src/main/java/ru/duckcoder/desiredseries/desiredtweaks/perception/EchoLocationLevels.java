package ru.duckcoder.desiredseries.desiredtweaks.perception;

import ru.duckcoder.desiredseries.desiredtweaks.core.effect.EchoLocationEffect;
import ru.duckcoder.desiredseries.desiredtweaks.perception.config.RadiusMap;

/**
 * Чистая логика маппинга уровня эффекта эхолокации в параметры.
 *
 * <p>Вынесено из {@link EchoLocationEffect} и из {@link OreHighlightService},
 * чтобы тестироваться без бутстрапа реестров.
 */
public final class EchoLocationLevels {

    private EchoLocationLevels() {}

    /**
     * Радиус сканирования в блоках для данного {@code amplifier}.
     *
     * <p>Amplifier 0-базирован: 0 → Level I, 1 → Level II.
     * Значения &gt;= 2 кэпятся на {@link RadiusMap#level2()}.
     *
     * @param amplifier 0-базированный уровень эффекта (0 = Level I)
     * @param map       конфигурируемые радиусы
     * @return радиус в блоках
     * @throws IllegalArgumentException если {@code amplifier} отрицателен
     */
    public static int radiusFor(int amplifier, RadiusMap map) {
        if (amplifier < 0) {
            throw new IllegalArgumentException("Negative amplifier: " + amplifier);
        }
        return amplifier == 0 ? map.level1() : map.level2();
    }
}