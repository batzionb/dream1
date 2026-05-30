package com.dream.game;

import com.jme3.math.Vector3f;

/** Axis-aligned box collider (matches the JS min/max layout). */
public final class Collider {
    public final Vector3f min = new Vector3f();
    public final Vector3f max = new Vector3f();
    public boolean goal;

    public Collider(float cx, float cy, float cz, float w, float h, float d, boolean goal) {
        float hx = w * 0.5f;
        float hy = h * 0.5f;
        float hz = d * 0.5f;
        min.set(cx - hx, cy - hy, cz - hz);
        max.set(cx + hx, cy + hy, cz + hz);
        this.goal = goal;
    }

    public static boolean overlap(Collider a, Collider b) {
        return a.min.x < b.max.x && a.max.x > b.min.x
                && a.min.y < b.max.y && a.max.y > b.min.y
                && a.min.z < b.max.z && a.max.z > b.min.z;
    }

    public static boolean overlapPlayer(Vector3f center, float hx, float hy, float hz, Collider c) {
        return center.x - hx < c.max.x && center.x + hx > c.min.x
                && center.y - hy < c.max.y && center.y + hy > c.min.y
                && center.z - hz < c.max.z && center.z + hz > c.min.z;
    }
}
