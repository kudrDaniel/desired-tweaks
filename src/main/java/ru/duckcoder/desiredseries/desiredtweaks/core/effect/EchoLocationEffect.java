package ru.duckcoder.desiredseries.desiredtweaks.core.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public class EchoLocationEffect extends MobEffect {
    public static final int COLOR = 0x4AEDD9;

    public EchoLocationEffect() {
        super(MobEffectCategory.BENEFICIAL, COLOR);
    }
}