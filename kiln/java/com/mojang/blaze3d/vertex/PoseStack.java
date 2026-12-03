package com.mojang.blaze3d.vertex;

import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Kiln's stand-in for the game's {@code PoseStack}: a stack of transforms (a position matrix and its normal matrix),
 * as the game's, done with JOML (D-357). Nothing is drawn with it: the mods that build a matrix with one (Ping Wheel's
 * projection of its pings) get the matrix the game's would give.
 */
public class PoseStack {
    public List<Pose> poses = new ArrayList<>();
    private int last;

    public PoseStack() {
        poses.add(new Pose());
    }

    public void translate(double x, double y, double z) {
        translate((float) x, (float) y, (float) z);
    }

    public void translate(float x, float y, float z) {
        last().translate(x, y, z);
    }

    public void translate(net.minecraft.world.phys.Vec3 v) {
        translate(v.x, v.y, v.z);
    }

    public void scale(float x, float y, float z) {
        last().scale(x, y, z);
    }

    public void rotate(Quaternionfc q) {
        last().rotate(q);
    }

    public void rotate(com.mojang.math.Axis axis, float radians) {
        rotate(axis.rotation(radians));
    }

    public void rotateDegrees(com.mojang.math.Axis axis, float degrees) {
        rotate(axis.rotationDegrees(degrees));
    }

    public void rotateAround(Quaternionfc q, float x, float y, float z) {
        last().rotateAround(q, x, y, z);
    }

    public void pushPose() {
        Pose top = last();
        last++;
        if (last >= poses.size()) {
            poses.add(top.copy());
        } else {
            poses.get(last).set(top);
        }
    }

    public void popPose() {
        if (last == 0) {
            throw new java.util.NoSuchElementException();
        }
        last--;
    }

    public Pose last() {
        return poses.get(last);
    }

    /** Whether only the bottom pose is left (the game's own check after a frame). */
    public boolean isEmpty() {
        return last == 0;
    }

    public void setIdentity() {
        last().pose.identity();
        last().normal.identity();
        last().trustedNormals = true;
    }

    public void mulPose(Matrix4fc m) {
        last().mulPose(m);
    }

    public void mulPose(com.mojang.math.Transformation t) {
        mulPose(t.getMatrix());
    }

    /** One transform: where points go ({@link #pose}) and where normals go ({@link #normal}). */
    public static class Pose {
        private final Matrix4f pose;
        private final Matrix3f normal;
        public boolean trustedNormals = true;

        public Pose() {
            this(new Matrix4f(), new Matrix3f());
        }

        private Pose(Matrix4f pose, Matrix3f normal) {
            this.pose = pose;
            this.normal = normal;
        }

        public void set(Pose other) {
            pose.set(other.pose);
            normal.set(other.normal);
            trustedNormals = other.trustedNormals;
        }

        public Matrix4f pose() {
            return pose;
        }

        public Matrix3f normal() {
            return normal;
        }

        public Vector3f transformNormal(Vector3fc v, Vector3f out) {
            return transformNormal(v.x(), v.y(), v.z(), out);
        }

        public Vector3f transformNormal(float x, float y, float z, Vector3f out) {
            Vector3f r = normal.transform(x, y, z, out);
            return trustedNormals ? r : r.normalize();
        }

        public Matrix4f translate(float x, float y, float z) {
            return pose.translate(x, y, z);
        }

        public void scale(float x, float y, float z) {
            pose.scale(x, y, z);
            if (Math.abs(x) == Math.abs(y) && Math.abs(y) == Math.abs(z)) {
                if (x < 0 || y < 0 || z < 0) {
                    normal.scale(Math.signum(x), Math.signum(y), Math.signum(z));
                }
                return;
            }
            normal.scale(1 / x, 1 / y, 1 / z);
            trustedNormals = false;
        }

        public void rotate(Quaternionfc q) {
            pose.rotate(q);
            normal.rotate(q);
        }

        public void rotateAround(Quaternionfc q, float x, float y, float z) {
            pose.rotateAround(q, x, y, z);
            normal.rotate(q);
        }

        public void mulPose(Matrix4fc m) {
            pose.mul(m);
            // The normal matrix of a general transform: the inverse transpose of its upper 3x3.
            normal.mul(new Matrix3f(m).invert().transpose());
            trustedNormals = false;
        }

        public Pose copy() {
            Pose p = new Pose(new Matrix4f(pose), new Matrix3f(normal));
            p.trustedNormals = trustedNormals;
            return p;
        }
    }
}
