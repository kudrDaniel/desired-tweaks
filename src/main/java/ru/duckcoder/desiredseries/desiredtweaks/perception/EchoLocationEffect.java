package ru.duckcoder.desiredseries.desiredtweaks.perception;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Маркерный эффект эхолокации.
 *
 * <p>Ничего не тикает: сервер синкает {@code MobEffectInstance} (id + duration
 * + amplifier) на клиент, а клиент по факту наличия эффекта запускает
 * сканирование через {@link OreHighlightService} и рендеринг через
 * {@code SubmitCustomGeometryEvent}. Логика маппинга уровня в радиус
 * живёт в {@link EchoLocationLevels}.
 */
public class EchoLocationEffect extends MobEffect {

    public static final int COLOR = 0x4AEDD9;

    public EchoLocationEffect() {
        super(MobEffectCategory.BENEFICIAL, COLOR);
    }
}