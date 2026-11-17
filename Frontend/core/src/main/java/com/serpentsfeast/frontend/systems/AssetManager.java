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
        putTexture("apple", "element/elementApple.png", "element/elementApple.jpg");
        putTexture("bomb", "element/elementBomb.png", "element/elementBomb.jpg");
        putTexture("stone", "element/elementStone.png", "element/elementStone.jpg");
        putTexture("boost", "element/elementBoost.png", "element/elementBoost.jpg");
        putTexture("shrink", "element/elementBodyShrinkage.png", "element/elementBodyShrinkage.jpg");
        putTexture("slow", "element/elementTimeSlowsDown.png", "element/elementTimeSlowsDown.jpg");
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
