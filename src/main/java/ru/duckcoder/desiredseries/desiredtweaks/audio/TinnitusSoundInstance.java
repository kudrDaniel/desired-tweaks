package ru.duckcoder.desiredseries.desiredtweaks.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import ru.duckcoder.desiredseries.desiredtweaks.core.DPEffects;

public class TinnitusSoundInstance extends AbstractTickableSoundInstance {

    private static final int MAX_TICKS = 100; // 5 секунд (20 тиков * 5)
    private int age = 0;

    public TinnitusSoundInstance(SoundEvent sound, float maxVolume) {
        super(sound, SoundSource.MASTER, SoundInstance.createUnseededRandom());
        this.looping = true; // Зацикливаем на время 5 секунд
        this.delay = 0;
        this.volume = maxVolume;
        this.pitch = 1.0f;
        this.relative = true; // Звук «в голове» игрока, без привязки к 3D-координатам
    }

    @Override
    public void tick() {
        var player = Minecraft.getInstance().player;
        if (player == null || !player.hasEffect(DPEffects.DEAFNESS) || age >= MAX_TICKS) {
            this.stop();
            return;
        }

        age++;
        // Плавное экспоненциальное затухание звона к концу 5-й секунды
        float progress = (float) age / MAX_TICKS;
        this.volume = Math.max(0.01f, (1.0f - progress) * (1.0f - progress) * 0.45f);
    }
}
