package com.serpentsfeast.frontend.systems;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import java.util.HashMap;
import java.util.Map;

public class AssetManager {
    private static AssetManager instance;
    private final Map<String, Texture> textures;

    private AssetManager() {
        textures = new HashMap<>();
        loadAssets();
    }

    public static AssetManager getInstance() {
        if (instance == null) {
            instance = new AssetManager();
        }
        return instance;
    }

    private void loadAssets() {
        putTexture("apple", "element/elementApple.png", "element/elementApple.jpg");
        putTexture("bomb", "element/elementBomb.png", "element/elementBomb.jpg");
        putTexture("stone", "element/elementStone.png", "element/elementStone.jpg");
        putTexture("boost", "element/elementBoost.png", "element/elementBoost.jpg");
        putTexture("shrink", "element/elementBodyShrinkage.png", "element/elementBodyShrinkage.jpg");
        putTexture("slow", "element/elementTimeSlowsDown.png", "element/elementTimeSlowsDown.jpg");

        // Tekstur Ular (Kepala, Badan, Belokan Halus, Ekor)
        putTexture("snake_head", "element/SnakeHead.png");
        putTexture("snake_body", "element/SnakeBody.png");
        putTexture("snake_tail", "element/SnakeTail.png");
        generateSnakeCornerTextures("element/SnakeBody.png");

        // Cover Game (630x500 bukan power-of-two, wajib tanpa mipmap agar tidak hitam di WebGL/HTML5)
        putTextureNoMipmap("cover", "ui/cover.png");
    }

    /**
     * Menghasilkan tekstur belokan ular melengkung 90 derajat yang menyambung mulus
     * antara sisi kiri dan sisi bawah tile dari tekstur badan ular lurus.
     */
    private void generateSnakeCornerTextures(String bodyPath) {
        FileHandle handle = resolveFileHandle(bodyPath);
        if (handle == null) {
            return;
        }
        Pixmap src = null;
        try {
            src = new Pixmap(handle);
            textures.put("snake_corner_cw", createCornerTexture(src, true));
            textures.put("snake_corner_ccw", createCornerTexture(src, false));
        } catch (Exception e) {
            Gdx.app.error("AssetManager", "Gagal membuat tekstur belokan ular", e);
        } finally {
            if (src != null) {
                src.dispose();
            }
        }
    }

    private Texture createCornerTexture(Pixmap src, boolean outerTop) {
        int srcW = src.getWidth();
        int srcH = src.getHeight();
        int size = Math.min(srcW, srcH);
        if (Gdx.app != null && Gdx.app.getType() == Application.ApplicationType.WebGL) {
            size = Math.min(128, size);
        }
        Pixmap dst = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        dst.setBlending(Pixmap.Blending.None);

        double maxIndex = Math.max(1, size - 1);
        for (int py = 0; py < size; py++) {
            double ny = (size - 1 - py) / maxIndex;
            for (int px = 0; px < size; px++) {
                double nx = px / maxIndex;
                double r = Math.sqrt(nx * nx + ny * ny);
                if (r <= 0.0 || r >= 1.0) {
                    dst.drawPixel(px, py, 0);
                    continue;
                }

                double theta = Math.atan2(ny, nx);
                double u = theta / (Math.PI * 0.5);
                double v = outerTop ? (1.0 - r) : r;

                double fx = Math.max(0.0, Math.min(srcW - 1.0, u * (srcW - 1.0)));
                double fy = Math.max(0.0, Math.min(srcH - 1.0, v * (srcH - 1.0)));
                dst.drawPixel(px, py, sampleBilinearRgba(src, fx, fy, srcW, srcH));
            }
        }

        try {
            Texture texture = new Texture(dst, true);
            texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
            return texture;
        } catch (Exception e) {
            Texture texture = new Texture(dst, false);
            texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            return texture;
        } finally {
            dst.dispose();
        }
    }

    private int sampleBilinearRgba(Pixmap src, double fx, double fy, int srcW, int srcH) {
        int x0 = (int) Math.floor(fx);
        int y0 = (int) Math.floor(fy);
        int x1 = Math.min(x0 + 1, srcW - 1);
        int y1 = Math.min(y0 + 1, srcH - 1);
        double tx = fx - x0;
        double ty = fy - y0;

        int[] pixels = {
            src.getPixel(x0, y0),
            src.getPixel(x1, y0),
            src.getPixel(x0, y1),
            src.getPixel(x1, y1)
        };
        double[] weights = {
            (1.0 - tx) * (1.0 - ty),
            tx * (1.0 - ty),
            (1.0 - tx) * ty,
            tx * ty
        };

        double rSum = 0.0;
        double gSum = 0.0;
        double bSum = 0.0;
        double aSum = 0.0;
        for (int i = 0; i < 4; i++) {
            int c = pixels[i];
            double a = (c & 0xff) / 255.0;
            double w = weights[i];
            rSum += ((c >>> 24) & 0xff) * a * w;
            gSum += ((c >>> 16) & 0xff) * a * w;
            bSum += ((c >>> 8) & 0xff) * a * w;
            aSum += a * w;
        }

        if (aSum <= 1e-4) {
            return 0;
        }

        int outR = clampByte((int) Math.round(rSum / aSum));
        int outG = clampByte((int) Math.round(gSum / aSum));
        int outB = clampByte((int) Math.round(bSum / aSum));
        int outA = clampByte((int) Math.round(aSum * 255.0));
        return (outR << 24) | (outG << 16) | (outB << 8) | outA;
    }

    private int clampByte(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private void putTexture(String key, String... candidatePaths) {
        Texture texture = loadFirstAvailable(candidatePaths);
        if (texture != null) {
            textures.put(key, texture);
        }
    }

    private void putTextureNoMipmap(String key, String... candidatePaths) {
        for (String path : candidatePaths) {
            FileHandle handle = resolveFileHandle(path);
            if (handle != null) {
                Texture texture = new Texture(handle, false);
                texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
                textures.put(key, texture);
                return;
            }
        }
    }

    private FileHandle resolveFileHandle(String path) {
        FileHandle internalHandle = Gdx.files.internal(path);
        if (internalHandle.exists()) {
            return internalHandle;
        }
        if (Gdx.app != null && Gdx.app.getType() != Application.ApplicationType.WebGL) {
            try {
                FileHandle localHandle = Gdx.files.local(path);
                if (localHandle.exists()) {
                    return localHandle;
                }
            } catch (Exception ignored) {}
        }
        return null;
    }

    private Texture loadFirstAvailable(String... candidatePaths) {
        for (String path : candidatePaths) {
            FileHandle handle = resolveFileHandle(path);
            if (handle != null) {
                try {
                    Texture texture = new Texture(handle, true);
                    texture.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
                    return texture;
                } catch (Exception e) {
                    Texture texture = new Texture(handle, false);
                    texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
                    return texture;
                }
            }
        }
        return null;
    }

    public Texture getTexture(String key) {
        return textures.get(key);
    }

    public void dispose() {
        for (Texture texture : textures.values()) {
            texture.dispose();
        }
        textures.clear();
        instance = null;
    }
}
