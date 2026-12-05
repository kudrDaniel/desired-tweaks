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
    private static final Map<UUID, Long> STUN_UNTIL_TICK = new HashMap<>();

    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getEntity() instanceof Mob mob)) return;
        if (mob instanceof Warden) return; // Варден обрабатывается отдельно в DPWardenDeafnessHandler
        if (!event.getEffectInstance().getEffect().is(DTEffects.DEAFNESS.getKey())) return;

        if (event.getOldEffectInstance() != null) {
            return;
        }

        mob.setTarget(null);
        mob.getNavigation().stop();
        mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);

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

    @SubscribeEvent
    public static void onEffectRemoved(MobEffectEvent.Remove event) {
        if (event.getEffect().is(DTEffects.DEAFNESS.getKey())) {
            STUN_UNTIL_TICK.remove(event.getEntity().getUUID());
        }
    }

    @SubscribeEvent
    public static void onEffectExpired(MobEffectEvent.Expired event) {
        if (event.getEffectInstance() != null
                && event.getEffectInstance().getEffect().is(DTEffects.DEAFNESS.getKey())) {
            STUN_UNTIL_TICK.remove(event.getEntity().getUUID());
        }
    }

    @SubscribeEvent
    public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide()) {
            STUN_UNTIL_TICK.remove(event.getEntity().getUUID());
        }
    }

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
