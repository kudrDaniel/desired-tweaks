package ru.duckcoder.desiredseries.desiredtweaks.audio;

import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.system.MemoryUtil;

import java.nio.ShortBuffer;

public final class TinnitusGenerator {
    private static final int SAMPLE_RATE = 44100;
    private static final int DURATION_SECONDS = 5;
    private static final double FREQ_PRIMARY = 7800.0;
    private static final double FREQ_SECONDARY = 7802.5;
    private static final double ATTACK_SECONDS = 0.05;
    private static final double DECAY_POWER = 1.8;
    private static final double AMPLITUDE = 14000.0;

    private static int bufferId = 0;
    private static int sourceId = 0;

    private TinnitusGenerator() {
    }

    private static boolean isContextValid() {
        return AL.getCapabilities() != null;
    }

    private static void ensureInitialized() {
        if (bufferId > 0 && sourceId > 0)
            return;

        int totalSamples = SAMPLE_RATE * DURATION_SECONDS;
        ShortBuffer pcm = MemoryUtil.memAllocShort(totalSamples);
        try {
            for (int i = 0; i < totalSamples; i++) {
                double t = (double) i / SAMPLE_RATE;
                double progress = (double) i / totalSamples;

                double attack = Math.min(1.0, t / ATTACK_SECONDS);
                double decay = Math.pow(1.0 - progress, DECAY_POWER);
                double envelope = attack * decay;

                double wave = 0.6 * Math.sin(2.0 * Math.PI * FREQ_PRIMARY * t)
                        + 0.4 * Math.sin(2.0 * Math.PI * FREQ_SECONDARY * t);

                short sample = (short) (wave * envelope * AMPLITUDE);
                pcm.put(sample);
            }
            pcm.flip();

            bufferId = AL10.alGenBuffers();
            AL10.alBufferData(bufferId, AL10.AL_FORMAT_MONO16, pcm, SAMPLE_RATE);

            sourceId = AL10.alGenSources();
            AL10.alSourcei(sourceId, AL10.AL_BUFFER, bufferId);
            AL10.alSourcei(sourceId, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
            AL10.alSource3f(sourceId, AL10.AL_POSITION, 0.0f, 0.0f, 0.0f);
        } finally {
            MemoryUtil.memFree(pcm);
        }
    }

    public static void play(float masterVolume) {
        if (masterVolume <= 0.0f || !isContextValid())
            return;

        ensureInitialized();
        if (sourceId <= 0)
            return;

        AL10.alSourceStop(sourceId);
        AL10.alSourcef(sourceId, AL10.AL_GAIN, Math.min(1.0f, masterVolume));
        AL10.alSourcePlay(sourceId);
    }

    public static void stop() {
        if (sourceId > 0 && isContextValid()) {
            AL10.alSourceStop(sourceId);
        }
    }

    public static void pause() {
        if (sourceId > 0 && isContextValid()
                && AL10.alGetSourcei(sourceId, AL10.AL_SOURCE_STATE) == AL10.AL_PLAYING) {
            AL10.alSourcePause(sourceId);
        }
    }

    public static void resume() {
        if (sourceId > 0 && isContextValid()
                && AL10.alGetSourcei(sourceId, AL10.AL_SOURCE_STATE) == AL10.AL_PAUSED) {
            AL10.alSourcePlay(sourceId);
        }
    }

    public static void cleanup() {
        if (isContextValid()) {
            if (sourceId > 0) {
                AL10.alSourceStop(sourceId);
                AL10.alDeleteSources(sourceId);
            }
            if (bufferId > 0) {
                AL10.alDeleteBuffers(bufferId);
            }
        }
        sourceId = 0;
        bufferId = 0;
    }

    public static void onSoundEngineReload() {
        bufferId = 0;
        sourceId = 0;
    }

    public static void setVolume(float masterVolume) {
        if (sourceId > 0 && isContextValid()) {
            AL10.alSourcef(sourceId, AL10.AL_GAIN, Math.max(0.0f, Math.min(1.0f, masterVolume)));
        }
    }
}
