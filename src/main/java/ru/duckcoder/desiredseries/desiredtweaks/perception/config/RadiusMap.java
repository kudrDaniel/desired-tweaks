package ru.duckcoder.desiredseries.desiredtweaks.perception.config;

/**
 * Набор радиусов подсветки для двух уровней эффекта эхолокации.
 *
 * <p>Уровень эффекта в Minecraft кодируется полем {@code amplifier},
 * которое <b>0-базировано</b>: amplifier {@code 0} — «Level I»,
 * amplifier {@code 1} — «Level II», и т.д. Радиус для amplifier &gt;= 2
 * берётся из {@link #level2()} (кэп, а не масштабирование).
 *
 * <p>Валидации значений нет: конфиг-парсер (следующий инкремент)
 * сам отвечает за то, чтобы сюда попадали осмысленные значения.
 * Значения по умолчанию — {@link #DEFAULT}.
 */
public record RadiusMap(int level1, int level2) {

    public static final RadiusMap DEFAULT = new RadiusMap(16, 24);
}