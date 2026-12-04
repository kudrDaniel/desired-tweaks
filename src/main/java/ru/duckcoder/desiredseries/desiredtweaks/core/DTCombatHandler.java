package ru.duckcoder.desiredseries.desiredtweaks.core;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID)
public class DTCombatHandler {

    @SubscribeEvent
    public static void onLivingDamagePost(LivingDamageEvent.Post event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;

        DamageSource source = event.getSource();
        float damage = event.getInflictedDamage();

        // 1. ЗВУКОВАЯ ВОЛНА ВАРДЕНА (Sonic Boom)
        if (source.is(DamageTypes.SONIC_BOOM)) {
            int baseDuration = DTServerConfig.SONIC_BOOM_DEAFNESS_DURATION.get();
            int duration = entity.hasEffect(DTEffects.ECHO_LOCATION) ? (int)(baseDuration * 1.5) : baseDuration;
            int amplifier = 1; // II уровень глухоты (автоматически собьет Эхолокацию в DPEffectInteractionHandler)

            applyOrExtendDeafness(entity, duration, amplifier);
            return;
        }

        // 2. БЛИЗКИЕ ВЗРЫВЫ (действуют на игроков и на всех мобов)
        if (source.is(DamageTypeTags.IS_EXPLOSION) && damage >= 4.0f) {
            int amplifier = damage >= 14.0f ? 1 : 0;

            float factor = Mth.clamp((damage - 4.0f) / 14.0f, 0.0f, 1.0f);
            int duration = Mth.lerpInt(factor, 100, 200); // 5..10 секунд

            if (amplifier > 0 && entity.hasEffect(DTEffects.ECHO_LOCATION)) {
                duration += 60;
            }

            applyOrExtendDeafness(entity, duration, amplifier);
        }
    }

    /**
     * Накладывает глухоту на любую живую сущность, не перебивая более сильный или долгий эффект.
     */
    private static void applyOrExtendDeafness(LivingEntity entity, int duration, int amplifier) {
        MobEffectInstance current = entity.getEffect(DTEffects.DEAFNESS);
        if (current != null) {
            if (current.getAmplifier() > amplifier) {
                return;
            }
            if (current.getAmplifier() == amplifier && current.getDuration() >= duration) {
                return;
            }
        }
        entity.addEffect(new MobEffectInstance(DTEffects.DEAFNESS, duration, amplifier, false, false, true));
    }
}
