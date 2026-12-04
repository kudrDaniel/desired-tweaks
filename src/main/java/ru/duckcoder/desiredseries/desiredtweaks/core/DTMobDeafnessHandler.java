package ru.duckcoder.desiredseries.desiredtweaks.core;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.warden.Warden;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID)
public class DTMobDeafnessHandler {

    // Хранит игровой тик, до которого моб находится в фазе активной дезориентации
    private static final Map<UUID, Long> STUN_UNTIL_TICK = new HashMap<>();

    /**
     * 1. Срабатывает при наложении эффекта глухоты на обычного моба.
     * Если эффект уже был активен (oldEffect != null), повторная дезориентация не запускается.
     */
    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getEntity() instanceof Mob mob)) return;
        if (mob instanceof Warden) return; // Варден обрабатывается отдельно в DPWardenDeafnessHandler
        if (!event.getEffectInstance().getEffect().is(DTEffects.DEAFNESS.getKey())) return;

        // Защита от повторного оглушения, если эффект уже висел на мобе
        if (event.getOldEffectInstance() != null) {
            return;
        }

        // Сбрасываем цель и прерываем текущее движение
        mob.setTarget(null);
        mob.getNavigation().stop();
        mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);

        // 5 секунд (100 тиков) для II уровня глухоты, 3 секунды (60 тиков) для I уровня
        long stunDuration = event.getEffectInstance().getAmplifier() > 0 
            ? DTServerConfig.DEAFNESS_STUN_TICKS_II.get() 
            : DTServerConfig.DEAFNESS_STUN_TICKS_I.get();
        STUN_UNTIL_TICK.put(mob.getUUID(), mob.level().getGameTime() + stunDuration);

        if (mob.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.POOF,
                    mob.getX(), mob.getEyeY() + 0.1, mob.getZ(),
                    6, 0.3, 0.2, 0.3, 0.02
            );
        }
    }

    /**
     * 2. Очистка таймера при принудительном снятии эффекта (например, ведром молока).
     */
    @SubscribeEvent
    public static void onEffectRemoved(MobEffectEvent.Remove event) {
        if (event.getEffect().is(DTEffects.DEAFNESS.getKey())) {
            STUN_UNTIL_TICK.remove(event.getEntity().getUUID());
        }
    }

    /**
     * 3. Очистка таймера при естественном окончании эффекта.
     */
    @SubscribeEvent
    public static void onEffectExpired(MobEffectEvent.Expired event) {
        if (event.getEffectInstance() != null
                && event.getEffectInstance().getEffect().is(DTEffects.DEAFNESS.getKey())) {
            STUN_UNTIL_TICK.remove(event.getEntity().getUUID());
        }
    }

    /**
     * 4. Очистка памяти, если моб умер или выгрузился из мира во время оглушения.
     */
    @SubscribeEvent
    public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide()) {
            STUN_UNTIL_TICK.remove(event.getEntity().getUUID());
        }
    }

    /**
     * 5. Поведение моба в фазе активной дезориентации: стоит на месте, растерянно крутит головой
     * и пускает легкий дымок. Когда таймер истекает, моб приходит в себя, даже если сам эффект зелья еще висит.
     */
    @SubscribeEvent
    public static void onMobTick(EntityTickEvent.Post event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getEntity() instanceof Mob mob)) return;
        if (mob instanceof Warden) return;

        UUID uuid = mob.getUUID();
        Long stunUntil = STUN_UNTIL_TICK.get(uuid);
        if (stunUntil == null) return;

        MobEffectInstance effect = mob.getEffect(DTEffects.DEAFNESS);
        if (effect == null || mob.level().getGameTime() >= stunUntil) {
            STUN_UNTIL_TICK.remove(uuid);
            return;
        }

        mob.getNavigation().stop();
        float lookOffset = (float) Math.sin(mob.tickCount * 0.25) * 35.0f;
        mob.setYHeadRot(mob.getYRot() + lookOffset);

        if (mob.tickCount % 12 == 0 && mob.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.SMOKE,
                    mob.getX(), mob.getEyeY() + 0.2, mob.getZ(),
                    2, 0.25, 0.15, 0.25, 0.01
            );
        }
    }

    /**
     * 6. Пока длится фаза дезориентации, моб не может взять в таргет цель дальше 4 блоков.
     */
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getEntity() instanceof Mob mob)) return;
        if (mob instanceof Warden) return;

        Long stunUntil = STUN_UNTIL_TICK.get(mob.getUUID());
        if (stunUntil != null && mob.level().getGameTime() < stunUntil) {
            var newTarget = event.getNewAboutToBeSetTarget();
            if (newTarget != null && newTarget.distanceToSqr(mob) > 16.0) {
                event.setCanceled(true);
            }
        }
    }
}
