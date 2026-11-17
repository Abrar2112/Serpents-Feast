package com.serpentsfeast.frontend.systems;

import com.badlogic.gdx.Gdx;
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
        // Menggunakan Gdx.files.local agar langsung membaca dari Working Directory (Frontend/assets)
        textures.put("apple", new Texture(Gdx.files.local("element/elementApple.png")));
        textures.put("bomb", new Texture(Gdx.files.local("element/elementBomb.png")));
        textures.put("stone", new Texture(Gdx.files.local("element/elementStone.png")));
        textures.put("boost", new Texture(Gdx.files.local("element/elementBoost.png")));
        textures.put("shrink", new Texture(Gdx.files.local("element/elementBodyShrinkage.png")));
        textures.put("slow", new Texture(Gdx.files.local("element/elementTimeSlowsDown.png")));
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
