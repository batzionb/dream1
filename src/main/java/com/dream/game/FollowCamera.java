package com.dream.game;

import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;

public final class FollowCamera {
    public float yaw;
    public float pitch = 0.35f;
    public float distance = 12f;
    public float targetOffsetY = 0.9f;
    public float minCamYFloor = 1.45f;

    private final Vector3f target = new Vector3f();
    private final Vector3f offset = new Vector3f();
    private final Vector3f camPos = new Vector3f();

    public void update(Camera cam, Vector3f playerPos) {
        target.set(playerPos.x, playerPos.y + targetOffsetY, playerPos.z);
        float cosP = (float) Math.cos(pitch);
        offset.set(
                distance * (float) Math.sin(yaw) * cosP,
                distance * (float) Math.sin(pitch),
                distance * (float) Math.cos(yaw) * cosP);
        camPos.set(target).addLocal(offset);
        float minCamY = Math.max(minCamYFloor, target.y - 2f);
        if (camPos.y < minCamY) {
            camPos.y = minCamY;
        }
        cam.setLocation(camPos);
        cam.lookAt(target, Vector3f.UNIT_Y);
    }

    public void applyMenuCamera(Camera cam) {
        cam.setLocation(new Vector3f(24, 16, 26));
        cam.lookAt(new Vector3f(1, 4.5f, -9), Vector3f.UNIT_Y);
    }

    public void clampPitch() {
        pitch = Math.max(0.12f, Math.min(1.35f, pitch));
    }
}
