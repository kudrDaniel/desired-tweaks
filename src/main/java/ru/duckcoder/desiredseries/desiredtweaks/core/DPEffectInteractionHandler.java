package ru.duckcoder.desiredseries.desiredtweaks.core;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID)
public class DPEffectInteractionHandler {

    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;

        MobEffectInstance added = event.getEffectInstance();

        // 1. НАЛОЖЕНА ГЛУХОТА
        if (added.getEffect().is(DPEffects.DEAFNESS.getKey())) {
            // Тяжелая контузия (II уровень и выше) полностью сбивает Эхолокацию
            if (added.getAmplifier() > 0 && entity.hasEffect(DPEffects.ECHO_LOCATION)) {
                entity.removeEffect(DPEffects.ECHO_LOCATION);
            }
            // I уровень глухоты оставляет Эхолокацию висеть (она временно подавляется на клиенте)
            return;
        }

        // 2. НАЛОЖЕНА ЭХОЛОКАЦИЯ
        if (added.getEffect().is(DPEffects.ECHO_LOCATION.getKey())) {
            MobEffectInstance currentDeafness = entity.getEffect(DPEffects.DEAFNESS);
            if (currentDeafness != null) {
                int deafAmp = currentDeafness.getAmplifier();
                // В любом случае лечим глухоту
                entity.removeEffect(DPEffects.DEAFNESS);

                // Если глухота была II уровня (тяжелая), зелье уходит на снятие контузии и не дает подсветку
                if (deafAmp > 0) {
                    entity.removeEffect(DPEffects.ECHO_LOCATION);
                }
            }
        }
    }
}
