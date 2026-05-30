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
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class SapotiManager {
    private static final Vector3f HALF = new Vector3f(0.22f, 0.32f, 0.18f);

    public static final class Sapoti {
        public final Node mesh;
        public final Vector3f home = new Vector3f();
        public final Vector3f center = new Vector3f();
        public final float patrolRadius;
        public final float patrolSpeed;
        public float phase;
        public boolean alive = true;

        Sapoti(Node mesh, float x, float y, float z, float r, float spd, float phase) {
            this.mesh = mesh;
            home.set(x, y, z);
            center.set(x, y, z);
            patrolRadius = r;
            patrolSpeed = spd;
            this.phase = phase;
            mesh.setLocalTranslation(x, y, z);
        }
    }

    private record Spot(float x, float y, float z, float r, float spd) {}

    private static final Spot[] SPOTS = {
            new Spot(3.0f, 0.32f, -2.1f, 1.0f, 1.1f),
            new Spot(-2.8f, 0.32f, -1.2f, 0.95f, 0.9f),
            new Spot(-3.5f, 0.32f, -2.4f, 0.85f, 1.2f),
            new Spot(1.2f, 1.37f, -6f, 0.55f, 1.0f),
            new Spot(4.2f, 2.22f, -11f, 0.55f, 1.15f),
            new Spot(0.2f, 3.05f, -16f, 0.5f, 0.95f),
            new Spot(-3.8f, 3.93f, -20f, 0.45f, 1.0f),
            new Spot(11f, 0.32f, 1.5f, 1.0f, 0.85f),
    };

    private final List<Sapoti> sapotis = new ArrayList<>();
    private final Random rnd = new Random();

    public List<Sapoti> spawn(AssetManager assets, Node root, List<Collider> colliders) throws IOException {
        Texture2D tex = TextureUtil.loadBillboardTexture(assets, "/Assets/textures/sapoti.png",
                TextureUtil.KeyMode.WHITE_FLOOD);
        float aspect = (float) tex.getImage().getWidth() / tex.getImage().getHeight();
        float height = 0.78f;
        float width = height * aspect;
        Quad quad = new Quad(width, height);
        quad.scaleTextureCoordinates(new Vector2f(1, -1));

        for (Spot s0 : SPOTS) {
            Spot s = resolveSpot(s0, colliders);
            Geometry geo = new Geometry("sapoti-sprite", quad);
            Material mat = new Material(assets, "Common/MatDefs/Misc/Unshaded.j3md");
            mat.setTexture("ColorMap", tex);
            mat.setBoolean("UseAlpha", true);
            mat.setFloat("AlphaDiscardThreshold", 0.03f);
            mat.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
            mat.getAdditionalRenderState().setDepthWrite(true);
            geo.setMaterial(mat);
            geo.setQueueBucket(com.jme3.renderer.queue.RenderQueue.Bucket.Transparent);
            geo.setLocalTranslation(-width * 0.5f, -height * 0.5f, 0);

            Node group = new Node("Sapoti");
            group.attachChild(geo);
            root.attachChild(group);
            sapotis.add(new Sapoti(group, s.x, s.y, s.z, s.r, s.spd, rnd.nextFloat() * (float) Math.PI * 2f));
        }
        return sapotis;
    }

    public void reset() {
        for (Sapoti s : sapotis) {
            s.alive = true;
            s.mesh.setCullHint(com.jme3.scene.Spatial.CullHint.Inherit);
            s.phase = rnd.nextFloat() * (float) Math.PI * 2f;
            s.mesh.setLocalTranslation(s.home);
            s.center.set(s.home);
        }
    }

    public int livingCount() {
        int n = 0;
        for (Sapoti s : sapotis) {
            if (s.alive) n++;
        }
        return n;
    }

    public void update(float dt, Player player, Camera camera, List<Collider> colliders) {
        for (Sapoti s : sapotis) {
            if (!s.alive) continue;

            s.phase += dt * s.patrolSpeed;
            float ox = (float) Math.sin(s.phase) * s.patrolRadius;
            float oz = (float) Math.cos(s.phase * 0.73f) * s.patrolRadius * 0.65f;
            float feetY = s.home.y - HALF.y;
            float nx = s.home.x + ox;
            float nz = s.home.z + oz;
            if (feetUnderLowOverhang(nx, nz, feetY, colliders)) {
                nx = s.home.x;
                nz = s.home.z;
            }
            s.mesh.setLocalTranslation(nx, s.home.y, nz);
            s.center.set(nx, s.home.y, nz);

            float dx = camera.getLocation().x - s.center.x;
            float dz = camera.getLocation().z - s.center.z;
            s.mesh.setLocalRotation(new Quaternion().fromAngles(0, (float) Math.atan2(dx, dz), 0));

            if (!overlapPlayer(s.center, player.position)) continue;

            float feetPlayerY = player.position.y - Player.HALF.y;
            float enemyTop = s.center.y + HALF.y;
            boolean stomp = player.velocity.y <= 0.35f
                    && feetPlayerY >= enemyTop - 0.2f
                    && feetPlayerY <= enemyTop + 0.42f;

            if (stomp) {
                s.alive = false;
                s.mesh.setCullHint(com.jme3.scene.Spatial.CullHint.Always);
                player.velocity.y = 6.2f;
                player.position.y = enemyTop + Player.HALF.y + 0.03f;
            }
        }
    }

    private static boolean overlapPlayer(Vector3f center, Vector3f playerPos) {
        return playerPos.x - Player.HALF.x < center.x + HALF.x
                && playerPos.x + Player.HALF.x > center.x - HALF.x
                && playerPos.y - Player.HALF.y < center.y + HALF.y
                && playerPos.y + Player.HALF.y > center.y - HALF.y
                && playerPos.z - Player.HALF.z < center.z + HALF.z
                && playerPos.z + Player.HALF.z > center.z - HALF.z;
    }

    private static boolean feetUnderLowOverhang(float x, float z, float feetY, List<Collider> colliders) {
        for (Collider c : colliders) {
            if (x <= c.min.x || x >= c.max.x || z <= c.min.z || z >= c.max.z) continue;
            if (c.min.y > feetY + 0.02f && c.min.y > 0.08f) return true;
        }
        return false;
    }

    private static Spot resolveSpot(Spot s, List<Collider> colliders) {
        float feetY = s.y - HALF.y;
        if (!feetUnderLowOverhang(s.x, s.z, feetY, colliders)) return s;

        float step = 0.45f;
        for (int ring = 1; ring <= 10; ring++) {
            for (int dz = -ring; dz <= ring; dz++) {
                for (int dx : new int[]{-ring, ring}) {
                    float x = s.x + dx * step;
                    float z = s.z + dz * step;
                    if (!feetUnderLowOverhang(x, z, feetY, colliders)) {
                        return new Spot(x, s.y, z, s.r, s.spd);
                    }
                }
                for (int dx = -ring + 1; dx <= ring - 1; dx++) {
                    for (int edgeZ : new int[]{-ring, ring}) {
                        float x = s.x + dx * step;
                        float z = s.z + edgeZ * step;
                        if (!feetUnderLowOverhang(x, z, feetY, colliders)) {
                            return new Spot(x, s.y, z, s.r, s.spd);
                        }
                    }
                }
            }
        }
        return new Spot(s.x, s.y, -1.8f, s.r, s.spd);
    }
}
