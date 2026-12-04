package ru.duckcoder.desiredseries.desiredtweaks.audio;

import org.lwjgl.openal.AL10;
import org.lwjgl.system.MemoryUtil;

import java.nio.ShortBuffer;

public final class TinnitusGenerator {

    private static int bufferId = -1;
    private static int sourceId = -1;

    private static void ensureInitialized() {
        if (bufferId != -1) return;

        int sampleRate = 44100;
        int durationSeconds = 5;
        int totalSamples = sampleRate * durationSeconds;

        ShortBuffer pcm = MemoryUtil.memAllocShort(totalSamples);
        try {
            // Две близкие частоты (3800 Гц и 3802.5 Гц) создают живое «плывущий» биение в ушах
            double freq1 = 7800.0;
            double freq2 = 7802.5;

            for (int i = 0; i < totalSamples; i++) {
                double t = (double) i / sampleRate;
                double progress = (double) i / totalSamples;

                // Мягкое нарастание за 50 мс (без щелчка) и плавное затухание к 5-й секунде
                double attack = Math.min(1.0, t / 0.05);
                double decay = Math.pow(1.0 - progress, 1.8);
                double envelope = attack * decay;

                double wave = 0.6 * Math.sin(2.0 * Math.PI * freq1 * t)
                            + 0.4 * Math.sin(2.0 * Math.PI * freq2 * t);

                short sample = (short) (wave * envelope * 14000);
                pcm.put(sample);
            }
            pcm.flip();

            bufferId = AL10.alGenBuffers();
            AL10.alBufferData(bufferId, AL10.AL_FORMAT_MONO16, pcm, sampleRate);

            sourceId = AL10.alGenSources();
            AL10.alSourcei(sourceId, AL10.AL_BUFFER, bufferId);
            AL10.alSourcei(sourceId, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
            AL10.alSource3f(sourceId, AL10.AL_POSITION, 0.0f, 0.0f, 0.0f);
        } finally {
            MemoryUtil.memFree(pcm);
        }
    }

    public static void play(float masterVolume) {
        if (masterVolume <= 0.0f) return;
        ensureInitialized();
        AL10.alSourceStop(sourceId);
        AL10.alSourcef(sourceId, AL10.AL_GAIN, masterVolume);
        AL10.alSourcePlay(sourceId);
    }

    public static void stop() {
        if (sourceId != -1) {
            AL10.alSourceStop(sourceId);
        }
    }

    public static void pause() {
        if (sourceId != -1 && AL10.alGetSourcei(sourceId, AL10.AL_SOURCE_STATE) == AL10.AL_PLAYING) {
            AL10.alSourcePause(sourceId);
        }
    }

    public static void resume() {
        if (sourceId != -1 && AL10.alGetSourcei(sourceId, AL10.AL_SOURCE_STATE) == AL10.AL_PAUSED) {
            AL10.alSourcePlay(sourceId);
        }
    }

    public static void onSoundEngineReload() {
        bufferId = -1;
        sourceId = -1;
    }
}
