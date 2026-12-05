package ru.duckcoder.desiredseries.desiredtweaks.core;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID)
public class DTEffectInteractionHandler {
    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;

        MobEffectInstance added = event.getEffectInstance();

        if (added.getEffect().is(DTEffects.DEAFNESS.getKey())) {
            if (added.getAmplifier() > 0 && entity.hasEffect(DTEffects.ECHO_LOCATION)) {
                entity.removeEffect(DTEffects.ECHO_LOCATION);
            }
            return;
        }

        if (added.getEffect().is(DTEffects.ECHO_LOCATION.getKey())) {
            MobEffectInstance currentDeafness = entity.getEffect(DTEffects.DEAFNESS);
            if (currentDeafness != null) {
                int deafAmp = currentDeafness.getAmplifier();
                entity.removeEffect(DTEffects.DEAFNESS);

                if (deafAmp > 0) {
                    entity.removeEffect(DTEffects.ECHO_LOCATION);
                }
            }
        }
    }
}
