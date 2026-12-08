package ru.duckcoder.desiredseries.desiredtweaks.core;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import ru.duckcoder.desiredseries.desiredtweaks.DesiredTweaks;

public final class DTPotions {
        public static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION,
                        DesiredTweaks.MOD_ID);

        private static final int DURATION_NORMAL = 3 * 60 * 20;
        private static final int DURATION_LONG = 8 * 60 * 20;
        private static final int DURATION_STRONG = 90 * 20;

        private static final int AMPLIFIER_I = 0;
        private static final int AMPLIFIER_II = 1;

        public static final DeferredHolder<Potion, Potion> ECHO_LOCATION = POTIONS.register("echo_location",
                        () -> new Potion(
                                        "echo_location",
                                        new MobEffectInstance(DTEffects.ECHO_LOCATION, DURATION_NORMAL, AMPLIFIER_I)));

        public static final DeferredHolder<Potion, Potion> LONG_ECHO_LOCATION = POTIONS.register("long_echo_location",
                        () -> new Potion(
                                        "long_echo_location",
                                        new MobEffectInstance(DTEffects.ECHO_LOCATION, DURATION_LONG, AMPLIFIER_I)));

        public static final DeferredHolder<Potion, Potion> STRONG_ECHO_LOCATION = POTIONS.register(
                        "strong_echo_location",
                        () -> new Potion(
                                        "strong_echo_location",
                                        new MobEffectInstance(DTEffects.ECHO_LOCATION, DURATION_STRONG, AMPLIFIER_II)));

        public static final DeferredHolder<Potion, Potion> DEAFNESS = POTIONS.register("deafness",
                        () -> new Potion(
                                        "deafness",
                                        new MobEffectInstance(DTEffects.DEAFNESS, DURATION_NORMAL, AMPLIFIER_I)));

        public static final DeferredHolder<Potion, Potion> LONG_DEAFNESS = POTIONS.register("long_deafness",
                        () -> new Potion(
                                        "long_deafness",
                                        new MobEffectInstance(DTEffects.DEAFNESS, DURATION_LONG, AMPLIFIER_I)));

        public static final DeferredHolder<Potion, Potion> STRONG_DEAFNESS = POTIONS.register("strong_deafness",
                        () -> new Potion(
                                        "strong_deafness",
                                        new MobEffectInstance(DTEffects.DEAFNESS, DURATION_STRONG, AMPLIFIER_II)));

        public static final DeferredHolder<Potion, Potion> DANGER_SENSE = POTIONS.register("danger_sense",
                        () -> new Potion(
                                        "danger_sense",
                                        new MobEffectInstance(DTEffects.DANGER_SENSE, DURATION_NORMAL, AMPLIFIER_I)));

        public static final DeferredHolder<Potion, Potion> LONG_DANGER_SENSE = POTIONS.register("long_danger_sense",
                        () -> new Potion(
                                        "long_danger_sense",
                                        new MobEffectInstance(DTEffects.DANGER_SENSE, DURATION_LONG, AMPLIFIER_I)));

        public static final DeferredHolder<Potion, Potion> STRONG_DANGER_SENSE = POTIONS.register("strong_danger_sense",
                        () -> new Potion(
                                        "strong_danger_sense",
                                        new MobEffectInstance(DTEffects.DANGER_SENSE, DURATION_STRONG, AMPLIFIER_II)));

        private DTPotions() {
        }

        public static void register(IEventBus modBus) {
                POTIONS.register(modBus);
        }
}