package ru.duckcoder.desiredseries.desiredtweaks.perception;

import java.util.ArrayList;
import java.util.List;

public final class TreasureTrailCalculator {
    public static final double STEP_SPACING = 0.55;
    public static final double LATERAL_OFFSET = 0.15;

    private TreasureTrailCalculator() {}

    public record TreasureTarget(int blockX, int blockZ) {
        public double centerX() {
            return blockX + 0.5;
        }

        public double centerZ() {
            return blockZ + 0.5;
        }
    }

    public record FootstepPoint(
            double x,
            double z,
            float yawRadians,
            boolean leftFoot,
            int index
    ) {}

    public static List<FootstepPoint> buildTrail(
            double startX,
            double startZ,
            float playerYawDegrees,
            TreasureTarget target,
            double maxRadius
    ) {
        double targetX = target.centerX();
        double targetZ = target.centerZ();

        double straightDistance = Math.hypot(targetX - startX, targetZ - startZ);
        if (straightDistance > maxRadius || straightDistance < 0.6) {
            return List.of();
        }

        double yawRad = Math.toRadians(playerYawDegrees);
        double lookX = -Math.sin(yawRad);
        double lookZ = Math.cos(yawRad);

        double leadDistance = Math.min(straightDistance * 0.45, 2.5);
        double ctrlX = startX + lookX * leadDistance;
        double ctrlZ = startZ + lookZ * leadDistance;

        List<FootstepPoint> steps = new ArrayList<>();
        int samples = 64;
        double prevX = startX;
        double prevZ = startZ;
        double accumulatedDist = 0.0;
        double nextStepDist = 0.70;
        int index = 0;

        for (int i = 1; i <= samples; i++) {
            double t = (double) i / samples;
            double invT = 1.0 - t;

            double bx = invT * invT * startX + 2.0 * invT * t * ctrlX + t * t * targetX;
            double bz = invT * invT * startZ + 2.0 * invT * t * ctrlZ + t * t * targetZ;

            double segLen = Math.hypot(bx - prevX, bz - prevZ);
            accumulatedDist += segLen;

            if (accumulatedDist >= nextStepDist) {
                double tanX = 2.0 * invT * (ctrlX - startX) + 2.0 * t * (targetX - ctrlX);
                double tanZ = 2.0 * invT * (ctrlZ - startZ) + 2.0 * t * (targetZ - ctrlZ);
                double tanLen = Math.hypot(tanX, tanZ);

                if (tanLen > 1e-5) {
                    double dirX = tanX / tanLen;
                    double dirZ = tanZ / tanLen;
                    double perpX = dirZ;
                    double perpZ = -dirX;
                    float yaw = (float) Math.atan2(dirX, dirZ);

                    boolean left = (index % 2 == 0);
                    double sideSign = left ? 1.0 : -1.0;

                    double px = bx + perpX * (LATERAL_OFFSET * sideSign);
                    double pz = bz + perpZ * (LATERAL_OFFSET * sideSign);

                    steps.add(new FootstepPoint(px, pz, yaw, left, index));
                    index++;
                    nextStepDist += STEP_SPACING;
                }
            }

            prevX = bx;
            prevZ = bz;
        }

        return List.copyOf(steps);
    }
}