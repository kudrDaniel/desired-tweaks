package ru.duckcoder.desiredseries.desiredtweaks.core;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;
import ru.duckcoder.desiredseries.desiredtweaks.core.effect.DeafnessEffect;
import ru.duckcoder.desiredseries.desiredtweaks.core.effect.EchoLocationEffect;

/**
 * Регистрация эффектов. Сам по себе {@link MobEffect} не тикает —
 * поэтому {@code applyEffectTick} не переопределяем.
 */
public final class DTEffects {

    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, DesiredTweaks.MOD_ID);

    public static final DeferredHolder<MobEffect, EchoLocationEffect> ECHO_LOCATION =
            EFFECTS.register("echo_location", EchoLocationEffect::new);

    public static final DeferredHolder<MobEffect, DeafnessEffect> DEAFNESS =
            EFFECTS.register("deafness", DeafnessEffect::new);

    private DTEffects() {}

    public static void register(IEventBus modBus) {
        EFFECTS.register(modBus);
    }
}