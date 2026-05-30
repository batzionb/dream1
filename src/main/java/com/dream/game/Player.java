package com.dream.game;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.Quaternion;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Quad;
import com.jme3.texture.Texture2D;

import java.io.IOException;
import java.util.List;

public final class Player {
    public static final Vector3f HALF = new Vector3f(0.4f, 0.8f, 0.4f);

    public enum CharacterId {
        LADYBUG,
        RENAROUGE
    }

    public final Vector3f position = new Vector3f();
    public final Vector3f velocity = new Vector3f();
    public boolean grounded;
    public final CharacterId characterId;
    public final Node mesh;

    private final Vector3f camForward = new Vector3f();
    private final Vector3f camRight = new Vector3f();
    private final Vector3f moveXZ = new Vector3f();
    private float walkPhase;
    private float walkBlend;

    public Player(AssetManager assets, Node root, Vector3f start, CharacterId id) throws IOException {
        characterId = id == CharacterId.RENAROUGE ? CharacterId.RENAROUGE : CharacterId.LADYBUG;
        position.set(start);
        mesh = createBillboard(assets, id);
        mesh.setLocalTranslation(position);
        root.attachChild(mesh);
    }

    private Node createBillboard(AssetManager assets, CharacterId id) throws IOException {
        Texture2D tex;
        float alphaTest;
        if (id == CharacterId.RENAROUGE) {
            tex = TextureUtil.loadSharpRenaTexture(assets, "/Assets/textures/renarouge.png");
            alphaTest = 0.05f;
        } else {
            tex = TextureUtil.loadBillboardTexture(assets, "/Assets/textures/ladybug.png",
                    TextureUtil.KeyMode.BLACK);
            alphaTest = 0.02f;
        }

        float aspect = (float) tex.getImage().getWidth() / tex.getImage().getHeight();
        float height = 1.68f;
        float width = height * aspect;
        Quad quad = new Quad(width, height);
        quad.scaleTextureCoordinates(new Vector2f(1, -1));
        Geometry geo = new Geometry("player-sprite", quad);
        Material mat = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
        mat.setTexture("ColorMap", tex);
        mat.setBoolean("UseAlpha", true);
        mat.setFloat("AlphaDiscardThreshold", alphaTest);
        mat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
        mat.getAdditionalRenderState().setDepthWrite(true);
        geo.setMaterial(mat);
        geo.setQueueBucket(com.jme3.renderer.queue.RenderQueue.Bucket.Transparent);
        geo.setLocalTranslation(-width * 0.5f, -height * 0.5f, 0);

        Node group = new Node("Player");
        group.attachChild(geo);
        return group;
    }

    public void update(
            float dt,
            boolean up, boolean down, boolean left, boolean right, boolean jump,
            List<Collider> colliders,
            float cameraYaw,
            Camera camera) {
        float moveSpeed = 9f;
        float jumpVel = 11f;
        float gravity = -32f;

        float wishForward = 0;
        float wishStrafe = 0;
        if (up) wishForward += 1;
        if (down) wishForward -= 1;
        if (right) wishStrafe += 1;
        if (left) wishStrafe -= 1;

        float sy = (float) Math.sin(cameraYaw);
        float cy = (float) Math.cos(cameraYaw);
        camForward.set(-sy, 0, -cy);
        camRight.set(cy, 0, -sy);

        moveXZ.set(0, 0, 0);
        if (wishForward != 0) {
            moveXZ.addLocal(camForward.x * wishForward, 0, camForward.z * wishForward);
        }
        if (wishStrafe != 0) {
            moveXZ.addLocal(camRight.x * wishStrafe, 0, camRight.z * wishStrafe);
        }
        if (moveXZ.lengthSquared() > 1e-6f) {
            moveXZ.normalizeLocal();
        }

        velocity.x = moveXZ.x * moveSpeed;
        velocity.z = moveXZ.z * moveSpeed;
        velocity.y += gravity * dt;

        if (grounded && jump) {
            velocity.y = jumpVel;
            grounded = false;
        }

        grounded = false;

        position.x += velocity.x * dt;
        resolveAxis('x', colliders);

        position.z += velocity.z * dt;
        resolveAxis('z', colliders);

        position.y += velocity.y * dt;
        resolveAxisY(colliders);

        float spdXZ = (float) Math.hypot(velocity.x, velocity.z);
        boolean wannaWalk = grounded && spdXZ > 0.45f;
        float walkTarget = wannaWalk ? 1f : 0f;
        walkBlend += (walkTarget - walkBlend) * (1f - (float) Math.exp(-dt * 9f));

        if (walkBlend > 0.01f) {
            walkPhase += dt * spdXZ * 2.8f + dt * (wannaWalk ? 2.4f : 0f);
        }

        float w = walkBlend;
        float t = walkPhase * 2f;
        float bob = (float) Math.sin(t) * 0.058f * w;
        float swayZ = (float) Math.sin(t + 0.6f) * 0.072f * w;
        float nodX = (float) Math.cos(t) * 0.05f * w;

        mesh.setLocalTranslation(position.x, position.y + bob, position.z);

        float dx = camera.getLocation().x - position.x;
        float dz = camera.getLocation().z - position.z;
        float yaw = (float) Math.atan2(dx, dz);
        mesh.setLocalRotation(new Quaternion().fromAngles(nodX, yaw, swayZ));
    }

    private void resolveAxis(char axis, List<Collider> colliders) {
        for (Collider c : colliders) {
            if (!Collider.overlapPlayer(position, HALF.x, HALF.y, HALF.z, c)) continue;

            if (axis == 'x') {
                if (velocity.x >= 0) {
                    position.x = c.min.x - HALF.x - 1e-4f;
                } else {
                    position.x = c.max.x + HALF.x + 1e-4f;
                }
                velocity.x = 0;
            } else {
                if (velocity.z >= 0) {
                    position.z = c.min.z - HALF.z - 1e-4f;
                } else {
                    position.z = c.max.z + HALF.z + 1e-4f;
                }
                velocity.z = 0;
            }
        }
    }

    private void resolveAxisY(List<Collider> colliders) {
        for (Collider c : colliders) {
            if (!Collider.overlapPlayer(position, HALF.x, HALF.y, HALF.z, c)) continue;

            if (velocity.y >= 0) {
                position.y = c.min.y - HALF.y - 1e-4f;
                velocity.y = 0;
            } else {
                position.y = c.max.y + HALF.y + 1e-4f;
                velocity.y = 0;
                grounded = true;
            }
        }
    }

    public boolean isOnGoal(List<Collider> colliders) {
        Collider goal = null;
        for (Collider c : colliders) {
            if (c.goal) {
                goal = c;
                break;
            }
        }
        if (goal == null || !grounded) return false;
        float feetY = position.y - HALF.y;
        if (feetY < goal.max.y - 0.08f || feetY > goal.max.y + 0.25f) return false;
        float pad = 0.2f;
        return position.x >= goal.min.x + pad && position.x <= goal.max.x - pad
                && position.z >= goal.min.z + pad && position.z <= goal.max.z - pad;
    }
}
