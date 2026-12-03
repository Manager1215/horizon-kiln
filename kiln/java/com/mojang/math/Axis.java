package com.mojang.math;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3fc;

/**
 * Kiln's stand-in for the game's {@code Axis}: a turn about one axis, as a quaternion or applied to a matrix, done with
 * JOML (D-357; a mod's {@code PoseStack.mulPose(Axis.YP.rotationDegrees(...))}).
 */
public interface Axis {
    Axis XN = of(-1, 0, 0);
    Axis XP = of(1, 0, 0);
    Axis YN = of(0, -1, 0);
    Axis YP = of(0, 1, 0);
    Axis ZN = of(0, 0, -1);
    Axis ZP = of(0, 0, 1);

    static Axis of(Vector3fc axis) {
        return of(axis.x(), axis.y(), axis.z());
    }

    private static Axis of(float x, float y, float z) {
        return new Axis() {
            @Override
            public Quaternionf rotation(float radians) {
                return new Quaternionf().rotationAxis(radians, x, y, z);
            }

            @Override
            public Matrix3f rotate(Matrix3f m, float radians) {
                return m.rotate(radians, x, y, z);
            }

            @Override
            public Matrix4f rotate(Matrix4f m, float radians) {
                return m.rotate(radians, x, y, z);
            }
        };
    }

    Quaternionf rotation(float radians);

    default Quaternionf rotationDegrees(float degrees) {
        return rotation((float) Math.toRadians(degrees));
    }

    Matrix3f rotate(Matrix3f m, float radians);

    Matrix4f rotate(Matrix4f m, float radians);
}
