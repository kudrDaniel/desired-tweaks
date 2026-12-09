package ru.duckcoder.desiredseries.desiredtweaks.perception;

import org.junit.jupiter.api.Test;
import ru.duckcoder.desiredseries.desiredtweaks.perception.TreasureTrailCalculator.FootstepPoint;
import ru.duckcoder.desiredseries.desiredtweaks.perception.TreasureTrailCalculator.TreasureTarget;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TreasureTrailCalculatorTest {

    @Test
    void returnsEmptyWhenTargetIsOutsideMaxRadius() {
        TreasureTarget target = new TreasureTarget(10, 0);
        List<FootstepPoint> steps = TreasureTrailCalculator.buildTrail(0.0, 0.0, -90.0f, target, 8.0);

        assertTrue(steps.isEmpty(), "Trails should not be generated if the treasure is beyond the maximum radius.");
    }

    @Test
    void buildsAlternatingFootstepsTowardTarget() {
        TreasureTarget target = new TreasureTarget(0, 6); // центр в (0.5, 6.5), взгляд на юг (yaw = 0)
        List<FootstepPoint> steps = TreasureTrailCalculator.buildTrail(0.5, 0.5, 0.0f, target, 8.0);

        assertTrue(steps.size() >= 6, "A sequence of several steps must be formed over a distance of 6 blocks.");

        for (int i = 0; i < steps.size(); i++) {
            FootstepPoint step = steps.get(i);
            assertEquals(i, step.index());
            assertEquals(i % 2 == 0, step.leftFoot(), "The left and right footprints must strictly alternate.");
        }

        FootstepPoint last = steps.get(steps.size() - 1);
        double distToTarget = Math.hypot(target.centerX() - last.x(), target.centerZ() - last.z());
        assertTrue(distToTarget < 1.0, "The sequence should lead to the location of the cache.");
    }

    @Test
    void curvesTrailWhenPlayerFacesAwayFromTreasure() {
        TreasureTarget target = new TreasureTarget(0, 6);
        List<FootstepPoint> steps = TreasureTrailCalculator.buildTrail(0.5, 0.5, 180.0f, target, 8.0);

        assertFalse(steps.isEmpty());
        FootstepPoint first = steps.get(0);
        assertTrue(first.z() < 0.5, "When viewed from behind, the path should begin in front of the player and unfold in an arc.");
    }
}
