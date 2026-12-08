package ru.duckcoder.desiredseries.desiredtweaks.perception;

import java.util.ArrayList;
import java.util.List;

public final class TreasureTrailCalculator {
    public static final double STEP_SPACING = 0.65;
    public static final double LATERAL_OFFSET = 0.16;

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
            int index,
            boolean destinationMark
    ) {}

    public static List<FootstepPoint> buildTrail(double startX, double startZ, TreasureTarget target, double maxRadius) {
        double targetX = target.centerX();
        double targetZ = target.centerZ();

        double dx = targetX - startX;
        double dz = targetZ - startZ;
        double distance = Math.hypot(dx, dz);

        if (distance > maxRadius) {
            return List.of();
        }

        List<FootstepPoint> steps = new ArrayList<>();

        if (distance < 1.1) {
            float yaw = distance > 1e-4 ? (float) Math.atan2(dx, dz) : 0.0f;
            addDestinationPair(steps, targetX, targetZ, yaw, 0);
            return List.copyOf(steps);
        }

        double dirX = dx / distance;
        double dirZ = dz / distance;
        double perpX = dirZ;
        double perpZ = -dirX;
        float yaw = (float) Math.atan2(dirX, dirZ);

        double currentDist = 0.75;
        double stopDist = distance - 0.55;
        int index = 0;

        while (currentDist <= stopDist) {
            boolean left = (index % 2 == 0);
            double sideSign = left ? 1.0 : -1.0;

            double px = startX + dirX * currentDist + perpX * (LATERAL_OFFSET * sideSign);
            double pz = startZ + dirZ * currentDist + perpZ * (LATERAL_OFFSET * sideSign);

            steps.add(new FootstepPoint(px, pz, yaw, left, index, false));
            index++;
            currentDist += STEP_SPACING;
        }

        addDestinationPair(steps, targetX, targetZ, yaw, index);
        return List.copyOf(steps);
    }

    private static void addDestinationPair(List<FootstepPoint> steps, double targetX, double targetZ, float yaw, int startIndex) {
        double dirX = Math.sin(yaw);
        double dirZ = Math.cos(yaw);
        double perpX = dirZ;
        double perpZ = -dirX;

        steps.add(new FootstepPoint(
                targetX + perpX * LATERAL_OFFSET,
                targetZ + perpZ * LATERAL_OFFSET,
                yaw, true, startIndex, true));
        steps.add(new FootstepPoint(
                targetX - perpX * LATERAL_OFFSET,
                targetZ - perpZ * LATERAL_OFFSET,
                yaw, false, startIndex + 1, true));
    }
}