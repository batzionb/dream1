package com.dream.game;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Box;
import com.jme3.texture.Image;
import com.jme3.texture.Texture2D;
import com.jme3.texture.plugins.AWTLoader;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class LevelBuilder {
    private static Texture2D facadeBase;
    private static Texture2D cobbleBase;

    private LevelBuilder() {}

    public static List<Collider> build(Node root, AssetManager assets) {
        List<Collider> colliders = new ArrayList<>();
        addGround(root, assets, colliders, 0, -0.75f, 0, 48, 1.5f, 48);

        addParisBuilding(root, assets, colliders, 0, 0.75f, -6, 10, 0.6f, 4, 0xf2ebe0, false);
        addParisBuilding(root, assets, colliders, 5, 1.6f, -11, 3, 0.6f, 3, 0xe8e0d4, false);
        addParisBuilding(root, assets, colliders, 1, 2.45f, -16, 4, 0.6f, 3, 0xede6dc, false);
        addParisBuilding(root, assets, colliders, -4, 3.35f, -20, 3.5f, 0.6f, 3.5f, 0xe5dfd4, false);
        addParisBuilding(root, assets, colliders, -8, 4.25f, -14, 3, 0.6f, 6, 0xeee8df, false);
        addParisBuilding(root, assets, colliders, -2, 5.2f, -8, 5, 0.6f, 3, 0xe2dcd2, false);
        addParisBuilding(root, assets, colliders, 4, 6.15f, -5, 3, 0.6f, 4, 0xefeae2, false);
        addParisBuilding(root, assets, colliders, 8, 6.7f, -3, 3, 0.6f, 3, 0xe8e4dc, false);
        addParisBuilding(root, assets, colliders, 12, 7.1f, -2, 4, 0.6f, 4, 0xffe8c4, true);
        addParisBuilding(root, assets, colliders, -14, 4, 6, 2, 0.4f, 2, 0xe8e2d8, false);
        addParisBuilding(root, assets, colliders, 8, 3.2f, 8, 2.5f, 0.4f, 2.5f, 0xdfd8cc, false);

        return colliders;
    }

    private static void addGround(
            Node root, AssetManager assets, List<Collider> colliders,
            float cx, float cy, float cz, float w, float h, float d) {
        Box box = new Box(w * 0.5f, h * 0.5f, d * 0.5f);
        Geometry geo = new Geometry("ground", box);
        Material mat = new Material(assets, "Common/MatDefs/Light/Lighting.j3md");
        mat.setTexture("DiffuseMap", getCobble(assets));
        mat.setColor("Diffuse", new ColorRGBA(0.77f, 0.72f, 0.66f, 1f));
        mat.setFloat("Shininess", 4f);
        geo.setMaterial(mat);
        geo.setLocalTranslation(cx, cy, cz);
        geo.setShadowMode(com.jme3.renderer.queue.RenderQueue.ShadowMode.Receive);
        root.attachChild(geo);
        colliders.add(new Collider(cx, cy, cz, w, h, d, false));
    }

    private static void addParisBuilding(
            Node root, AssetManager assets, List<Collider> colliders,
            float cx, float cy, float cz, float w, float h, float d, int tintRgb, boolean isGoal) {
        float bottom = cy - h * 0.5f;
        float roofH = h >= 0.32f ? Math.max(0.07f, Math.min(h * 0.22f, 0.45f)) : 0f;
        float corniceH = roofH > 0 ? Math.max(0.035f, Math.min(h * 0.12f, roofH * 0.55f)) : 0f;
        float bodyH = h - roofH - corniceH;

        if (bodyH < h * 0.38f) {
            corniceH = 0;
            bodyH = h - roofH;
        }
        if (roofH <= 0) {
            corniceH = 0;
            bodyH = h;
        }

        float bodyCenterY = bottom + bodyH * 0.5f;
        float corniceCenterY = bottom + bodyH + corniceH * 0.5f;
        float roofCenterY = bottom + bodyH + corniceH + roofH * 0.5f;

        ColorRGBA tint = rgb(tintRgb);
        Geometry body = boxGeo("building-body", w, bodyH, d, assets, tint, isGoal);
        body.setLocalTranslation(cx, bodyCenterY, cz);
        body.setShadowMode(com.jme3.renderer.queue.RenderQueue.ShadowMode.CastAndReceive);
        root.attachChild(body);

        if (corniceH > 0.001f && roofH > 0) {
            Geometry cornice = boxGeo("cornice", w * 1.08f, corniceH, d * 1.08f, assets,
                    new ColorRGBA(0.82f, 0.77f, 0.69f, 1f), false);
            cornice.setLocalTranslation(cx, corniceCenterY, cz);
            cornice.setShadowMode(com.jme3.renderer.queue.RenderQueue.ShadowMode.CastAndReceive);
            root.attachChild(cornice);
        }

        if (roofH > 0) {
            ColorRGBA roofColor = isGoal
                    ? new ColorRGBA(0.42f, 0.35f, 0.25f, 1f)
                    : new ColorRGBA(0.35f, 0.35f, 0.38f, 1f);
            Geometry roof = boxGeo("roof", w * 1.06f, roofH, d * 1.06f, assets, roofColor, isGoal);
            roof.setLocalTranslation(cx, roofCenterY, cz);
            roof.setShadowMode(com.jme3.renderer.queue.RenderQueue.ShadowMode.CastAndReceive);
            root.attachChild(roof);
        }

        colliders.add(new Collider(cx, cy, cz, w, h, d, isGoal));
    }

    private static Geometry boxGeo(
            String name, float w, float h, float d, AssetManager assets,
            ColorRGBA color, boolean emissiveGoal) {
        Box box = new Box(w * 0.5f, h * 0.5f, d * 0.5f);
        Geometry geo = new Geometry(name, box);
        Material mat = new Material(assets, "Common/MatDefs/Light/Lighting.j3md");
        mat.setTexture("DiffuseMap", getFacade(assets));
        mat.setColor("Diffuse", color);
        if (emissiveGoal) {
            mat.setColor("Ambient", new ColorRGBA(1f, 0.69f, 0.13f, 1f));
            mat.setFloat("Shininess", 32f);
        } else {
            mat.setFloat("Shininess", 8f);
        }
        geo.setMaterial(mat);
        return geo;
    }

    private static ColorRGBA rgb(int hex) {
        float r = ((hex >> 16) & 0xff) / 255f;
        float g = ((hex >> 8) & 0xff) / 255f;
        float b = (hex & 0xff) / 255f;
        return new ColorRGBA(r, g, b, 1f);
    }

    private static Texture2D getFacade(AssetManager assets) {
        if (facadeBase == null) {
            facadeBase = toTexture(assets, createHaussmannFacade());
        }
        return facadeBase;
    }

    private static Texture2D getCobble(AssetManager assets) {
        if (cobbleBase == null) {
            cobbleBase = toTexture(assets, createCobble());
        }
        return cobbleBase;
    }

    private static Texture2D toTexture(AssetManager assets, BufferedImage img) {
        AWTLoader loader = new AWTLoader();
        Image jmeImage = loader.load(img, false);
        Texture2D tex = new Texture2D(jmeImage);
        tex.setWrap(Texture2D.WrapMode.Repeat);
        return tex;
    }

    private static BufferedImage createHaussmannFacade() {
        int w = 160;
        int h = 240;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new java.awt.Color(0xe4, 0xd8, 0xc6));
        g.fillRect(0, 0, w, h);

        Random rnd = new Random(42);
        g.setColor(new java.awt.Color(200, 188, 170, 64));
        for (int i = 0; i < 120; i++) {
            g.fillRect(rnd.nextInt(w), rnd.nextInt(h), 2, 2);
        }

        int winW = 22;
        int winH = 32;
        int gapX = 14;
        int gapY = 16;
        int margin = 12;
        int rows = (h - margin * 2) / (winH + gapY);
        int cols = Math.max(2, (w - margin * 2) / (winW + gapX));

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int x = margin + col * (winW + gapX);
                int y = margin + row * (winH + gapY);
                g.setColor(new java.awt.Color(0x4a, 0x55, 0x68));
                g.fillRect(x, y, winW, winH);
                g.setColor(new java.awt.Color(0x1e, 0x24, 0x33));
                g.fillRect(x + 3, y + 4, winW - 6, winH - 10);
                g.setColor(new java.awt.Color(0xb5, 0xa8, 0x92));
                g.drawRect(x, y, winW, winH);
            }
        }
        g.dispose();
        return img;
    }

    private static BufferedImage createCobble() {
        int s = 256;
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new java.awt.Color(0xbf, 0xae, 0x9e));
        g.fillRect(0, 0, s, s);
        Random rnd = new Random(7);
        int cell = 28;
        for (int gy = 0; gy < s; gy += cell) {
            for (int gx = 0; gx < s; gx += cell) {
                float shift = ((gy / cell) % 2) * (cell / 3f);
                int v = 68 + rnd.nextInt(14);
                g.setColor(new java.awt.Color(v, v - 4, v - 8));
                g.fillRect((int) (gx + shift + 1), gy + 1, cell - 3, cell - 3);
                g.setColor(new java.awt.Color(0x8f, 0x82, 0x75));
                g.drawRect((int) (gx + shift), gy, cell - 2, cell - 2);
            }
        }
        g.dispose();
        return img;
    }
}
