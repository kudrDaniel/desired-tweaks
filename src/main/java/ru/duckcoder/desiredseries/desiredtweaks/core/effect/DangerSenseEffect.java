package ru.duckcoder.desiredseries.desiredtweaks.core.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public class DangerSenseEffect extends MobEffect {
    public static final int COLOR = 0xD9383A;

    public DangerSenseEffect() {
        super(MobEffectCategory.BENEFICIAL, COLOR);
    }
}
