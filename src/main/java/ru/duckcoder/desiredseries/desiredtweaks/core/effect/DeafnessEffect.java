package ru.duckcoder.desiredseries.desiredtweaks.core.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Маркерный эффект глухоты.
 *
 * <p>Аудио-фильтр (low-pass, срез высоких частот) — задача клиентского
 * модуля, появится в одном из следующих инкрементов. Здесь только
 * регистрация категории/цвета; усиленная версия (amplifier 1) режет
 * частоты агрессивнее — конкретные параметры фильтра тоже в клиенте.
 */
public class DeafnessEffect extends MobEffect {

    public static final int COLOR = 0x555555;

    public DeafnessEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
    }
}