package ru.duckcoder.desiredseries.desiredtweaks.compat;

import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.api.v0.IrisProgram;
import ru.duckcoder.desiredseries.desiredtweaks.client.DTClientSetup;

public final class IrisCompat {
    private IrisCompat() {
    }

    public static void registerPipelines() {
        IrisApi api = IrisApi.getInstance();
        api.assignPipeline(DTClientSetup.LINES_NO_DEPTH, IrisProgram.LINES);
        api.assignPipeline(DTClientSetup.BLOCK_XRAY, IrisProgram.PARTICLES_TRANSLUCENT);
        api.assignPipeline(DTClientSetup.DANGER_CLOUD, IrisProgram.PARTICLES_TRANSLUCENT);
        api.assignPipeline(DTClientSetup.DANGER_CLOUD_SENSE, IrisProgram.PARTICLES_TRANSLUCENT);
        api.assignPipeline(DTClientSetup.TREASURE_FOOTSTEPS, IrisProgram.PARTICLES_TRANSLUCENT);
    }

    public static boolean isShaderPackInUse() {
        return IrisApi.getInstance().isShaderPackInUse();
    }
}
