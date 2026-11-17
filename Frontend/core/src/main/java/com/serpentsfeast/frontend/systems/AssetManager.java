package com.serpentsfeast.frontend.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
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
        putTexture("apple", "element/elementApple.jpg", "element/elementApple.png");
        putTexture("bomb", "element/elementBomb.jpg", "element/elementBomb.png");
        putTexture("stone", "element/elementStone.jpg", "element/elementStone.png");
        putTexture("boost", "element/elementBoost.jpg", "element/elementBoost.png");
        putTexture("shrink", "element/elementBodyShrinkage.jpg", "element/elementBodyShrinkage.png");
        putTexture("slow", "element/elementTimeSlowsDown.jpg", "element/elementTimeSlowsDown.png");
    }

    private void putTexture(String key, String... candidatePaths) {
        Texture texture = loadTexture(candidatePaths);
        if (texture != null) {
            textures.put(key, texture);
        } else {
            Gdx.app.error("AssetManager", "Gagal memuat tekstur untuk key: " + key);
        }
    }

    private Texture loadTexture(String... candidatePaths) {
        for (String path : candidatePaths) {
            FileHandle handle = Gdx.files.internal(path);
            if (handle.exists()) {
                return new Texture(handle);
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
