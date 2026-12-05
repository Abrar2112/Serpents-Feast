package com.serpentsfeast.frontend.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import java.util.HashMap;
import java.util.Map;

/**
 * AudioManager - Singleton & Flyweight Cache untuk Audio Sistem di Serpent's Feast.
 * Berada di package com.serpentsfeast.frontend.audio bersama AudioKey dan SoundType.
 */
public class AudioManager {

    // 1. Konstanta Audio Keys (Sama dengan AudioKey untuk kemudahan akses)
    public static final String BGM_STAGE      = AudioKey.BGM_STAGE;
    public static final String BGM_MAIN       = AudioKey.BGM_MAIN;

    public static final String SFX_EAT        = AudioKey.SFX_EAT;
    public static final String SFX_BOMB       = AudioKey.SFX_BOMB;
    public static final String SFX_HIT_STONE  = AudioKey.SFX_HIT_STONE;
    public static final String SFX_HIT_SELF   = AudioKey.SFX_HIT_SELF;
    public static final String SFX_MOVE       = AudioKey.SFX_MOVE;
    public static final String SFX_GET_ITEM   = AudioKey.SFX_GET_ITEM;

    // 2. Singleton Instance & State
    private static AudioManager instance;

    // Flyweight Cache
    private final Map<String, Sound> sfxMap = new HashMap<>();
    private final Map<String, Music> bgmMap = new HashMap<>();

    // Volume & Audio State
    private float masterVolume = 1.0f;
    private float bgmVolume = 0.45f;
    private float sfxVolume = 1.0f; // Default 100% agar SFX terdengar jelas
    private boolean muted = false;

    private static final String PREFS_NAME = "serpentsfeast";
    private static final String PREF_BGM_VOL = "audio_bgm_vol";
    private static final String PREF_SFX_VOL = "audio_sfx_vol";
    private static final String PREF_MUTED = "audio_muted";

    private Music currentBgm;
    private String currentBgmKey;
    private boolean initialized = false;

    // Private constructor (Singleton)
    private AudioManager() {}

    public static synchronized AudioManager getInstance() {
        if (instance == null) {
            instance = new AudioManager();
        }
        return instance;
    }

    // 3. Inisialisasi Audio
    /**
     * Memuat semua aset audio (BGM dan SFX) ke dalam Flyweight cache.
     * Mencari file secara otomatis dari folder audio/ atau root assets.
     */
    public void init() {
        if (initialized) return;

        loadAudioPreferences();

        // --- Load BGM ---
        Music bgm = loadMusic("bgm.wav", "bgm.mp3");
        if (bgm != null) {
            bgm.setLooping(true);
            bgm.setVolume(muted ? 0f : (bgmVolume * masterVolume));
            bgmMap.put(BGM_STAGE, bgm);
            bgmMap.put(BGM_MAIN, bgm);
        }

        // --- Load SFX ---
        // 1. Eat (Apel/Makanan)
        Sound sfxEat = loadSound("eat.mp3", "eat.wav");
        if (sfxEat != null) {
            sfxMap.put(SFX_EAT, sfxEat);
        }

        // 2. Bomb (Ledakan bom arena)
        Sound sfxBomb = loadSound("bomb.mp3", "bomb.wav");
        if (sfxBomb != null) {
            sfxMap.put(SFX_BOMB, sfxBomb);
        }

        // 3. Tabrak Batu (Hit stone / rock obstacle)
        Sound sfxHitStone = loadSound("hit_stone.wav", "hit_stone.mp3");
        if (sfxHitStone != null) {
            sfxMap.put(SFX_HIT_STONE, sfxHitStone);
        }

        // 4. Tabrak Diri Sendiri (Self-collision / bite)
        Sound sfxHitSelf = loadSound("hit_self.wav", "hit_self.mp3", "death.mp3");
        if (sfxHitSelf != null) {
            sfxMap.put(SFX_HIT_SELF, sfxHitSelf);
        }

        // 5. Suara Tombol WASD (Move / Slither blip)
        Sound sfxMove = loadSound("move.wav", "move.mp3", "shoot.mp3");
        if (sfxMove != null) {
            sfxMap.put(SFX_MOVE, sfxMove);
        }

        // 6. Get Item / Power-Up Ability
        Sound sfxGetItem = loadSound("get_item.mp3", "get_item.wav");
        if (sfxGetItem != null) {
            sfxMap.put(SFX_GET_ITEM, sfxGetItem);
        }

        initialized = true;
    }

    // 4. Resolusi File Audio yang Fleksibel
    private FileHandle resolveFileHandle(String fileName) {
        String[] candidatePrefixes = {"audio/", "assets/audio/", "Frontend/assets/audio/", ""};
        for (String prefix : candidatePrefixes) {
            String path = prefix + fileName;
            try {
                FileHandle handle = Gdx.files.internal(path);
                if (handle.exists()) {
                    return handle;
                }
            } catch (Exception ignored) {}
        }
        return null;
    }

    private Sound loadSound(String... fileNames) {
        for (String name : fileNames) {
            FileHandle handle = resolveFileHandle(name);
            if (handle != null) {
                try {
                    return Gdx.audio.newSound(handle);
                } catch (Exception e) {
                    Gdx.app.error("AudioManager", "Gagal memuat Sound: " + handle.path(), e);
                }
            }
        }
        return null;
    }

    private Music loadMusic(String... fileNames) {
        for (String name : fileNames) {
            FileHandle handle = resolveFileHandle(name);
            if (handle != null) {
                try {
                    return Gdx.audio.newMusic(handle);
                } catch (Exception e) {
                    Gdx.app.error("AudioManager", "Gagal memuat Music: " + handle.path(), e);
                }
            }
        }
        return null;
    }

    // 5. Kontrol BGM (Background Music)
    public void playBGM() {
        playBGM(BGM_MAIN);
    }

    public void playBGM(String key) {
        if (!initialized) init();

        Music bgm = bgmMap.get(key);
        if (bgm != null) {
            if (currentBgm != null && currentBgm != bgm && currentBgm.isPlaying()) {
                currentBgm.stop();
            }
            currentBgm = bgm;
            currentBgmKey = key;
            currentBgm.setVolume(muted ? 0f : (bgmVolume * masterVolume));
            if (!currentBgm.isPlaying()) {
                currentBgm.play();
            }
        }
    }

    public void stopBGM() {
        if (currentBgm != null) {
            currentBgm.stop();
        }
    }

    public void pauseBGM() {
        if (currentBgm != null && currentBgm.isPlaying()) {
            currentBgm.pause();
        }
    }

    public void resumeBGM() {
        if (currentBgm != null && !currentBgm.isPlaying()) {
            currentBgm.play();
        }
    }

    public boolean isBgmPlaying() {
        return currentBgm != null && currentBgm.isPlaying();
    }

    // 6. Kontrol SFX (Sound Effects)
    public void playSFX(String key) {
        playSFX(key, sfxVolume, 1.0f);
    }

    public void playSFX(String key, float volume) {
        playSFX(key, volume, 1.0f);
    }

    public void playSFX(String key, float volume, float pitch) {
        if (muted) return;
        if (!initialized) init();

        Sound sfx = sfxMap.get(key);
        if (sfx != null) {
            float finalVolume = Math.max(0f, Math.min(1f, volume * masterVolume));
            sfx.play(finalVolume, pitch, 0f);
        }
    }

    // Memainkan suara ketika ular memakan makanan/apel.
    public void playEat() {
        playSFX(SFX_EAT, sfxVolume, 1.0f);
    }

    // Memainkan suara ledakan bom rintangan.
    public void playBomb() {
        playSFX(SFX_BOMB, sfxVolume, 1.0f);
    }

    // Memainkan suara ketika ular menabrak batu / rintangan arena.
    public void playHitStone() {
        playSFX(SFX_HIT_STONE, sfxVolume, 1.0f);
    }

    // Memainkan suara ketika ular menabrak tubuhnya sendiri.
    public void playHitSelf() {
        playSFX(SFX_HIT_SELF, sfxVolume, 1.0f);
    }

    // Memainkan suara taktil lembut dan jelas ketika pemain menekan tombol WASD.
    public void playMove() {
        playSFX(SFX_MOVE, sfxVolume * 0.9f, 1.0f);
    }

    // Memainkan suara ketika ular mendapatkan item ability / power-up.
    public void playGetItem() {
        playSFX(SFX_GET_ITEM, sfxVolume, 1.0f);
    }

    // 7. Pengaturan Volume & Mute
    public void setMasterVolume(float volume) {
        this.masterVolume = Math.max(0f, Math.min(1f, volume));
        updateBgmVolume();
    }

    public float getMasterVolume() {
        return masterVolume;
    }

    public void setBgmVolume(float volume) {
        this.bgmVolume = Math.max(0f, Math.min(1f, volume));
        if (this.bgmVolume > 0.001f && this.muted) {
            this.muted = false;
        }
        updateBgmVolume();
        saveAudioPreferences();
    }

    public float getBgmVolume() {
        return bgmVolume;
    }

    public void setSfxVolume(float volume) {
        this.sfxVolume = Math.max(0f, Math.min(1f, volume));
        if (this.sfxVolume > 0.001f && this.muted) {
            this.muted = false;
            updateBgmVolume();
        }
        saveAudioPreferences();
    }

    public float getSfxVolume() {
        return sfxVolume;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
        updateBgmVolume();
        saveAudioPreferences();
    }

    private void loadAudioPreferences() {
        try {
            if (Gdx.app != null) {
                Preferences prefs = Gdx.app.getPreferences(PREFS_NAME);
                this.bgmVolume = Math.max(0f, Math.min(1f, prefs.getFloat(PREF_BGM_VOL, 0.45f)));
                this.sfxVolume = Math.max(0f, Math.min(1f, prefs.getFloat(PREF_SFX_VOL, 1.0f)));
                this.muted = prefs.getBoolean(PREF_MUTED, false);
            }
        } catch (Exception ignored) {}
    }

    private void saveAudioPreferences() {
        try {
            if (Gdx.app != null) {
                Preferences prefs = Gdx.app.getPreferences(PREFS_NAME);
                prefs.putFloat(PREF_BGM_VOL, bgmVolume);
                prefs.putFloat(PREF_SFX_VOL, sfxVolume);
                prefs.putBoolean(PREF_MUTED, muted);
                prefs.flush();
            }
        } catch (Exception ignored) {}
    }

    public boolean isMuted() {
        return muted;
    }

    public void toggleMute() {
        setMuted(!muted);
    }

    private void updateBgmVolume() {
        if (currentBgm != null) {
            currentBgm.setVolume(muted ? 0f : (bgmVolume * masterVolume));
        }
    }

    // 8. Pembersihan Memori (Dispose)
    public void dispose() {
        stopBGM();
        for (Music music : bgmMap.values()) {
            if (music != null) {
                music.dispose();
            }
        }
        for (Sound sound : sfxMap.values()) {
            if (sound != null) {
                sound.dispose();
            }
        }
        bgmMap.clear();
        sfxMap.clear();
        currentBgm = null;
        currentBgmKey = null;
        initialized = false;
    }
}
