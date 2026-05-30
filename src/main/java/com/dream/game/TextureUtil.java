package com.dream.game;

import com.jme3.asset.AssetManager;
import com.jme3.texture.Image;
import com.jme3.texture.Texture2D;
import com.jme3.texture.plugins.AWTLoader;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

public final class TextureUtil {
    private TextureUtil() {}

    public static Texture2D loadBillboardTexture(AssetManager assets, String resourcePath, KeyMode mode)
            throws IOException {
        BufferedImage img = readImage(resourcePath);
        BufferedImage keyed = switch (mode) {
            case BLACK -> keyBlack(img);
            case BORDER -> keyBorderBackground(img, 52);
            case WHITE_FLOOD -> keyWhiteFlood(img, 236);
            case NONE -> img;
        };
        return toTexture(assets, keyed);
    }

    public static Texture2D loadSharpRenaTexture(AssetManager assets, String resourcePath) throws IOException {
        BufferedImage img = keyBorderBackground(readImage(resourcePath), 52);
        img = upscale(img, 2);
        img = sharpen(img, 0.62f);
        return toTexture(assets, img);
    }

    public static Texture2D loadSkyTexture(AssetManager assets, String resourcePath) throws IOException {
        return toTexture(assets, readImage(resourcePath));
    }

    private static BufferedImage readImage(String resourcePath) throws IOException {
        try (InputStream in = TextureUtil.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new IOException("Missing resource: " + resourcePath);
            }
            BufferedImage img = ImageIO.read(in);
            if (img == null) {
                throw new IOException("Could not decode: " + resourcePath);
            }
            return toArgb(img);
        }
    }

    private static BufferedImage toArgb(BufferedImage src) {
        if (src.getType() == BufferedImage.TYPE_INT_ARGB) {
            return src;
        }
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return out;
    }

    private static Texture2D toTexture(AssetManager assets, BufferedImage img) {
        AWTLoader loader = new AWTLoader();
        Image jmeImage = loader.load(img, false);
        Texture2D tex = new Texture2D(jmeImage);
        tex.setMagFilter(Texture2D.MagFilter.Bilinear);
        tex.setMinFilter(Texture2D.MinFilter.BilinearNoMipMaps);
        return tex;
    }

    private static BufferedImage keyBlack(BufferedImage src) {
        BufferedImage out = copy(src);
        int w = out.getWidth();
        int h = out.getHeight();
        int[] px = out.getRGB(0, 0, w, h, null, 0, w);
        for (int i = 0; i < px.length; i++) {
            int p = px[i];
            int r = (p >> 16) & 0xff;
            int g = (p >> 8) & 0xff;
            int b = p & 0xff;
            if (r < 32 && g < 32 && b < 32) {
                px[i] = 0;
            }
        }
        out.setRGB(0, 0, w, h, px, 0, w);
        return out;
    }

    private static BufferedImage keyWhiteFlood(BufferedImage src, int minChannel) {
        BufferedImage out = copy(src);
        int w = out.getWidth();
        int h = out.getHeight();
        int[] px = out.getRGB(0, 0, w, h, null, 0, w);
        boolean[] transparent = new boolean[w * h];
        boolean[] visited = new boolean[w * h];
        ArrayDeque<int[]> q = new ArrayDeque<>();

        for (int x = 0; x < w; x++) {
            enqueueWhite(x, 0, w, h, px, minChannel, transparent, visited, q);
            enqueueWhite(x, h - 1, w, h, px, minChannel, transparent, visited, q);
        }
        for (int y = 0; y < h; y++) {
            enqueueWhite(0, y, w, h, px, minChannel, transparent, visited, q);
            enqueueWhite(w - 1, y, w, h, px, minChannel, transparent, visited, q);
        }
        while (!q.isEmpty()) {
            int[] p = q.removeFirst();
            int x = p[0];
            int y = p[1];
            enqueueWhite(x + 1, y, w, h, px, minChannel, transparent, visited, q);
            enqueueWhite(x - 1, y, w, h, px, minChannel, transparent, visited, q);
            enqueueWhite(x, y + 1, w, h, px, minChannel, transparent, visited, q);
            enqueueWhite(x, y - 1, w, h, px, minChannel, transparent, visited, q);
        }
        for (int i = 0; i < transparent.length; i++) {
            if (transparent[i]) {
                px[i] = 0;
            }
        }
        out.setRGB(0, 0, w, h, px, 0, w);
        return out;
    }

    private static void enqueueWhite(
            int x, int y, int w, int h, int[] px, int minChannel,
            boolean[] transparent, boolean[] visited, ArrayDeque<int[]> q) {
        if (x < 0 || x >= w || y < 0 || y >= h) return;
        int id = y * w + x;
        if (visited[id]) return;
        int p = px[id];
        int r = (p >> 16) & 0xff;
        int g = (p >> 8) & 0xff;
        int b = p & 0xff;
        if (r < minChannel || g < minChannel || b < minChannel) return;
        visited[id] = true;
        transparent[id] = true;
        q.addLast(new int[]{x, y});
    }

    private static BufferedImage keyBorderBackground(BufferedImage src, int tolerance) {
        BufferedImage out = copy(src);
        int w = out.getWidth();
        int h = out.getHeight();
        int[] px = out.getRGB(0, 0, w, h, null, 0, w);
        int step = Math.max(1, Math.min(6, Math.max(w, h) / 120));
        List<int[]> palette = new ArrayList<>();

        for (int x = 0; x < w; x += step) {
            pushPalette(palette, px, x, 0, w);
            pushPalette(palette, px, x, h - 1, w);
        }
        for (int y = 0; y < h; y += step) {
            pushPalette(palette, px, 0, y, w);
            pushPalette(palette, px, w - 1, y, w);
        }
        if (palette.isEmpty()) {
            return out;
        }

        for (int i = 0; i < px.length; i++) {
            int p = px[i];
            if (((p >> 24) & 0xff) < 8) continue;
            int r = (p >> 16) & 0xff;
            int g = (p >> 8) & 0xff;
            int b = p & 0xff;
            float minD = Float.MAX_VALUE;
            for (int[] c : palette) {
                float d = dist(r, g, b, c[0], c[1], c[2]);
                if (d < minD) minD = d;
            }
            if (minD < tolerance || (r < 22 && g < 22 && b < 22)) {
                px[i] = 0;
            }
        }
        out.setRGB(0, 0, w, h, px, 0, w);
        return out;
    }

    private static void pushPalette(List<int[]> palette, int[] px, int x, int y, int w) {
        int p = px[y * w + x];
        int r = (p >> 16) & 0xff;
        int g = (p >> 8) & 0xff;
        int b = p & 0xff;
        for (int[] c : palette) {
            if (dist(r, g, b, c[0], c[1], c[2]) < 26) return;
        }
        if (palette.size() < 150) {
            palette.add(new int[]{r, g, b});
        }
    }

    private static float dist(int r, int g, int b, int r2, int g2, int b2) {
        float dr = r - r2;
        float dg = g - g2;
        float db = b - b2;
        return (float) Math.sqrt(dr * dr + dg * dg + db * db);
    }

    private static BufferedImage upscale(BufferedImage src, int scale) {
        int w = src.getWidth() * scale;
        int h = src.getHeight() * scale;
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }

    private static BufferedImage sharpen(BufferedImage src, float strength) {
        BufferedImage out = copy(src);
        int w = src.getWidth();
        int h = src.getHeight();
        int[] s = src.getRGB(0, 0, w, h, null, 0, w);
        int[] d = out.getRGB(0, 0, w, h, null, 0, w);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                int p = s[i];
                if (((p >> 24) & 0xff) < 8) {
                    d[i] = 0;
                    continue;
                }
                if (x == 0 || x == w - 1 || y == 0 || y == h - 1) {
                    d[i] = p;
                    continue;
                }
                int r = clamp(channelSharp(s, w, x, y, 0, strength));
                int g = clamp(channelSharp(s, w, x, y, 1, strength));
                int b = clamp(channelSharp(s, w, x, y, 2, strength));
                d[i] = (p & 0xff000000) | (r << 16) | (g << 8) | b;
            }
        }
        out.setRGB(0, 0, w, h, d, 0, w);
        return out;
    }

    private static int channelSharp(int[] px, int w, int x, int y, int channel, float k) {
        int center = channelAt(px, w, x, y, channel);
        int blurred = channelAt(px, w, x, y - 1, channel)
                + channelAt(px, w, x, y + 1, channel)
                + channelAt(px, w, x - 1, y, channel)
                + channelAt(px, w, x + 1, y, channel);
        return Math.round(center * (1 + 4 * k) - k * blurred);
    }

    private static int channelAt(int[] px, int w, int x, int y, int channel) {
        int p = px[y * w + x];
        return switch (channel) {
            case 0 -> (p >> 16) & 0xff;
            case 1 -> (p >> 8) & 0xff;
            default -> p & 0xff;
        };
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    private static BufferedImage copy(BufferedImage src) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return out;
    }

    public enum KeyMode {
        NONE,
        BLACK,
        BORDER,
        WHITE_FLOOD
    }
}
