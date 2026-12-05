package ru.duckcoder.desiredseries.desiredtweaks.core.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public class DeafnessEffect extends MobEffect {
    public static final int COLOR = 0x555555;

    public DeafnessEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
    }
}