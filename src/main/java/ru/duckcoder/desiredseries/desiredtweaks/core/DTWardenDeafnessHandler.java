package ru.duckcoder.desiredseries.desiredtweaks.core;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;

@EventBusSubscriber(modid = DesiredTweaks.MOD_ID)
public class DTWardenDeafnessHandler {

    // Дистанция, на которой оглушенный Варден всё еще может почувствовать игрока вплотную
    private static final double CLOSE_CONTACT_RANGE_SQR = 3.5 * 3.5;

    /**
     * 1. Мгновенная реакция на попадание зелья глухоты в Вардена (срыв атаки и дезориентация).
     */
    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getEntity() instanceof Warden warden)) return;
        if (!event.getEffectInstance().is(DTEffects.DEAFNESS)) return;

        // Сбрасываем текущую цель и память о звуках / зарядке Sonic Boom
        disorientWarden(warden);

        if (warden.level() instanceof ServerLevel serverLevel) {
            // Визуальный и звуковой отклик, что Варден оглушен
            serverLevel.sendParticles(
                    ParticleTypes.SCULK_CHARGE_POP,
                    warden.getX(), warden.getEyeY(), warden.getZ(),
                    18, 0.45, 0.35, 0.45, 0.05
            );
            serverLevel.playSound(
                    null, warden.blockPosition(),
                    SoundEvents.WARDEN_TENDRIL_CLICKS, SoundSource.HOSTILE,
                    1.5f, 0.5f // Заниженный тон создает ощущение «заглохших» сенсоров
            );
        }
    }

    /**
     * 2. Поддержание состояния глухоты каждый тик: подавление слуховой ярости и блокировка Sonic Boom.
     */
    @SubscribeEvent
    public static void onWardenTick(EntityTickEvent.Post event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getEntity() instanceof Warden warden)) return;
        if (!warden.hasEffect(DTEffects.DEAFNESS)) return;

        Brain<Warden> brain = warden.getBrain();
        // Стираем только задержку активного выстрела (срываем зарядку),
        // а кулдаун наоборот УДЕРЖИВАЕМ активным, чтобы он не мог начать новую атаку
        brain.eraseMemory(MemoryModuleType.SONIC_BOOM_SOUND_DELAY);
        brain.setMemoryWithExpiry(MemoryModuleType.SONIC_BOOM_COOLDOWN, Unit.INSTANCE, 40L);
        brain.eraseMemory(MemoryModuleType.DISTURBANCE_LOCATION);

        // Раз в 5 тиков сбрасываем ярость к игрокам, которые не подошли вплотную
        if (warden.tickCount % 5 == 0 && warden.level() instanceof ServerLevel serverLevel) {
            for (Player player : serverLevel.players()) {
                if (player.distanceToSqr(warden) > CLOSE_CONTACT_RANGE_SQR) {
                    warden.clearAnger(player);
                }
            }

            if (warden.getTarget() != null && warden.getTarget().distanceToSqr(warden) > CLOSE_CONTACT_RANGE_SQR) {
                warden.setTarget(null);
                brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
            }
        }

        if (warden.tickCount % 10 == 0 && warden.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.SMOKE,
                    warden.getX(), warden.getEyeY() + 0.2, warden.getZ(),
                    3, 0.35, 0.2, 0.35, 0.01
            );
        }
    }


    /**
     * 3. Не даем оглушенному Вардену брать в таргет цели на дистанции (по звуку).
     */
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getEntity() instanceof Warden warden)) return;
        if (!warden.hasEffect(DTEffects.DEAFNESS)) return;

        var newTarget = event.getNewAboutToBeSetTarget();
        if (newTarget != null && newTarget.distanceToSqr(warden) > CLOSE_CONTACT_RANGE_SQR) {
            event.setCanceled(true);
        }
    }

    private static void disorientWarden(Warden warden) {
        warden.setTarget(null);
        Brain<Warden> brain = warden.getBrain();
        brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
        brain.eraseMemory(MemoryModuleType.ROAR_TARGET);
        brain.eraseMemory(MemoryModuleType.DISTURBANCE_LOCATION);
        brain.eraseMemory(MemoryModuleType.SONIC_BOOM_SOUND_DELAY);
        brain.setMemoryWithExpiry(MemoryModuleType.SONIC_BOOM_COOLDOWN, Unit.INSTANCE, 40L);
    }
}
